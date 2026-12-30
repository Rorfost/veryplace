package com.veryplace.account.internal.google;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.common.RateLimit;
import com.veryplace.common.TestPictures;
import com.veryplace.common.internal.ratelimit.TestLimits;
import com.veryplace.storage.FileStorageTestConfiguration;
import java.awt.Color;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Goes through the whole login, like a browser. Only Google is a copy. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestLimits.class,
    GoogleLoginTests.WhoAmIController.class
})
// Lets each test choose its own network address.
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "FORWARD_HEADERS_STRATEGY=native")
@ExtendWith(OutputCaptureExtension.class)
class GoogleLoginTests {

    private static final FakeGoogle GOOGLE = new FakeGoogle();

    private static final String START = "/api/v1/auth/google";
    private static final String CALLBACK = "/api/v1/auth/google/callback";
    private static final String WHO_AM_I = "/test/who-is-it";
    private static final String ME = "/api/v1/accounts/me";

    private static final String WEBSITE = "http://localhost:3000";
    private static final String LOGIN_PAGE = WEBSITE + "/login";

    private static final String SESSION_COOKIE = "__Host-session";
    private static final int ONE_DAY = 24 * 60 * 60;
    private static final int THIRTY_DAYS = 30 * ONE_DAY;

    // New ones for each test, because these tests really save their accounts and tries.
    private final String googleId = UUID.randomUUID().toString();
    private final String email = UUID.randomUUID() + "@gmail.com";
    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    int port;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestLimits limits;

    @Autowired
    TransactionTemplate transaction;

    @Autowired
    FakeEmailSender emails;

    @DynamicPropertySource
    static void useTheFakeGoogle(DynamicPropertyRegistry settings) {
        settings.add("veryplace.google-login.client-id", () -> FakeGoogle.CLIENT_ID);
        settings.add("veryplace.google-login.client-secret", () -> FakeGoogle.CLIENT_SECRET);
        settings.add("veryplace.google-login.login-address", () -> GOOGLE.address("/login"));
        settings.add("veryplace.google-login.token-address", () -> GOOGLE.address("/token"));
        settings.add("veryplace.google-login.keys-address", () -> GOOGLE.address("/keys"));
        settings.add("veryplace.google-login.photo-addresses", () -> GOOGLE.address("/(photos|moved)/.+"));
        settings.add("veryplace.frontend.address", () -> WEBSITE);
    }

    // The way to Google

    @Test
    void sendsTheUserToGoogle() throws Exception {
        var response = get(START, "");

        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(location(response)).asString().startsWith(GOOGLE.address("/login?"));
        assertThat(FakeGoogle.parameters(location(response)))
                .containsEntry("client_id", FakeGoogle.CLIENT_ID)
                .containsEntry("response_type", "code")
                .containsEntry("redirect_uri", WEBSITE + CALLBACK)
                .containsEntry("prompt", "select_account")
                .containsEntry("code_challenge_method", "S256")
                .containsKeys("state", "nonce", "code_challenge")
                .hasEntrySatisfying(
                        "scope",
                        scope -> assertThat(scope.split(" ")).containsExactlyInAnyOrder("openid", "email", "profile"));
    }

    @Test
    void forgetsAnUnfinishedLoginAfterTenMinutes() throws Exception {
        var session = cookie(get(START, ""), SESSION_COOKIE).orElseThrow();

        assertThat(session).doesNotContain("Max-Age", "Expires");
        assertThat(secondsWithoutUse(session)).isEqualTo(600);
    }

    // Which account the user gets

    @Test
    void createsAConfirmedAccountWithoutAPassword() throws Exception {
        var response = logIn(user("name", "Raj Patel"));

        assertThat(location(response)).hasToString(LOGIN_PAGE);

        var account = account(email);
        assertThat(account)
                .containsEntry("name", "Raj Patel")
                .containsEntry("google_id", googleId)
                .containsEntry("password_hash", null);
        assertThat(account.get("email_verified_at")).isNotNull();
        assertThat(whoAmI(response)).isEqualTo(account.get("id").toString());
        assertThat(historyOf(email)).containsExactly("LOGGED_IN_WITH_GOOGLE");
    }

    @Test
    void savesTheEmailInLowercase() throws Exception {
        logIn(user("email", email.toUpperCase()));

        assertThat(account(email)).containsEntry("google_id", googleId);
    }

    @ParameterizedTest
    @MethodSource("names")
    void cleansTheName(String googleName, String savedName) throws Exception {
        logIn(user("name", googleName));

        assertThat(account(email)).containsEntry("name", savedName);
    }

    static Stream<Arguments> names() {
        return Stream.of(
                Arguments.of("  Raj \u00a0\u2003 Patel ", "Raj Patel"),
                Arguments.of("Raj\r\nBcc: someone", "Raj Bcc: someone"),
                Arguments.of("r".repeat(150), "r".repeat(100)),
                // Each of these is one letter for us, but two for Java.
                Arguments.of("\uD83D\uDE00".repeat(101), "\uD83D\uDE00".repeat(100)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " \u2003 "})
    void usesTheStartOfTheEmailWhenThereIsNoName(String googleName) throws Exception {
        logIn(user("name", googleName));

        assertThat(account(email)).containsEntry("name", email.split("@")[0]);
    }

    @Test
    void usesTheStartOfTheEmailWhenGoogleSendsNoName() throws Exception {
        var user = user();
        user.remove("name");

        logIn(user);

        assertThat(account(email)).containsEntry("name", email.split("@")[0]);
    }

    @Test
    void findsTheSameAccountWhenTheGoogleEmailChanged() throws Exception {
        var first = whoAmI(logIn(user()));
        var newEmail = UUID.randomUUID() + "@gmail.com";

        var second = logIn(user("email", newEmail));

        assertThat(whoAmI(second)).isEqualTo(first);
        assertThat(account(email)).containsEntry("google_id", googleId);
        assertThat(countAccounts(newEmail)).isZero();
    }

    @Test
    void connectsGoogleToAnAccountWithTheSameGmailAddress() throws Exception {
        var accountId = createAccount(email, true);

        var response = logIn(user("name", "Another name"));

        assertThat(whoAmI(response)).isEqualTo(accountId.toString());
        assertThat(account(email))
                .containsEntry("google_id", googleId)
                .containsEntry("password_hash", "old-hash")
                .containsEntry("name", "Old name");
        await().untilAsserted(() -> assertThat(emails.sentTo(email))
                .singleElement()
                .satisfies(message -> assertThat(message.subject()).isEqualTo("Google login was added")));
        assertThat(historyOf(email)).containsExactly("GOOGLE_CONNECTED", "LOGGED_IN_WITH_GOOGLE");
    }

    @Test
    void sendsTheEmailOnlyWhenGoogleIsAdded() throws Exception {
        createAccount(email, true);

        logIn(user());
        await().untilAsserted(() -> assertThat(emails.sentTo(email)).hasSize(1));
        logIn(user());

        await().during(Duration.ofMillis(500))
                .untilAsserted(() -> assertThat(emails.sentTo(email)).hasSize(1));
    }

    @Test
    void connectsGoogleToAnAccountOfAGoogleWorkspace() throws Exception {
        var workEmail = UUID.randomUUID() + "@company.example";
        var accountId = createAccount(workEmail, true);
        var user = user("email", workEmail);
        user.put("hd", "company.example");

        assertThat(whoAmI(logIn(user))).isEqualTo(accountId.toString());
        assertThat(account(workEmail)).containsEntry("google_id", googleId);
    }

    // Google checked this address once, but it cannot know who owns it today.
    @ParameterizedTest
    @ValueSource(strings = {"@yahoo.example", "@not-gmail.com", "@gmail.com.example"})
    void asksForThePasswordWhenGoogleIsNotSureAboutTheEmail(String domain) throws Exception {
        var otherEmail = UUID.randomUUID() + domain;
        createAccount(otherEmail, true);

        assertRefused(logIn(user("email", otherEmail)), "PASSWORD_LOGIN_NEEDED");

        assertThat(account(otherEmail)).containsEntry("google_id", null);
    }

    // A stranger may have signed up with this email and could know the password.
    @Test
    void takesAnUnconfirmedAccountAwayFromAStranger() throws Exception {
        var accountId = createAccount(email, false);
        jdbc.sql("""
                        INSERT INTO email_verifications (account_id, token_hash, created_at, expires_at)
                        VALUES (?, sha256(?::text::bytea), now(), now() + interval '1 day')
                        """).params(accountId, googleId).update();

        var response = logIn(user("name", "The owner"));

        assertThat(whoAmI(response)).isEqualTo(accountId.toString());

        var account = account(email);
        assertThat(account)
                .containsEntry("google_id", googleId)
                .containsEntry("password_hash", null)
                .containsEntry("name", "The owner");
        assertThat(account.get("email_verified_at")).isNotNull();
        assertThat(jdbc.sql("SELECT count(*) FROM email_verifications WHERE account_id = ?")
                        .param(accountId)
                        .query(Integer.class)
                        .single())
                .isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"@gmail.com", "@yahoo.example"})
    void refusesADeletedAccount(String domain) throws Exception {
        var deletedEmail = UUID.randomUUID() + domain;
        createAccount(deletedEmail, true);
        delete(deletedEmail);

        assertRefused(logIn(user("email", deletedEmail)), "ACCOUNT_DELETED");

        assertThat(account(deletedEmail)).containsEntry("google_id", null);
        assertThat(historyOf(deletedEmail)).isEmpty();
        await().untilAsserted(() -> assertThat(emails.sentTo(deletedEmail))
                .singleElement()
                .satisfies(message -> assertThat(message.subject()).isEqualTo("Restore your account")));
    }

    @Test
    void refusesADeletedAccountThatUsedGoogle() throws Exception {
        logIn(user());
        delete(email);

        assertRefused(logIn(user()), "ACCOUNT_DELETED");

        assertThat(historyOf(email)).containsExactly("LOGGED_IN_WITH_GOOGLE");
        await().untilAsserted(() -> assertThat(emails.sentTo(email)).hasSize(1));
    }

    /** Also when the user has deleted the account, because Google must not send the link to restore it. */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void refusesABlockedAccount(boolean isDeleted) throws Exception {
        logIn(user());
        jdbc.sql("UPDATE accounts SET blocked_at = now(), block_reason = 'SPAM' WHERE email = ?")
                .param(email)
                .update();
        if (isDeleted) {
            delete(email);
        }

        assertRefused(logIn(user()), "ACCOUNT_BLOCKED");

        assertThat(emails.sentTo(email)).isEmpty();
    }

    @Test
    void refusesASecondGoogleAccountWithTheSameEmail() throws Exception {
        logIn(user());

        assertRefused(logIn(user("sub", "another-" + googleId)), "OTHER_GOOGLE_ACCOUNT");

        assertThat(account(email)).containsEntry("google_id", googleId);
    }

    @Test
    void refusesAnEmailThatGoogleDidNotCheck() throws Exception {
        assertRefused(logIn(user("email_verified", false)), "GOOGLE_EMAIL_NOT_VERIFIED");

        var withoutAnswer = user();
        withoutAnswer.remove("email_verified");
        assertRefused(logIn(withoutAnswer), "GOOGLE_EMAIL_NOT_VERIFIED");

        var withoutEmail = user();
        withoutEmail.remove("email");
        assertRefused(logIn(withoutEmail), "GOOGLE_EMAIL_NOT_VERIFIED");

        assertThat(countAccounts(email)).isZero();
    }

    @Test
    void createsOneAccountForTwoFirstLoginsAtTheSameMoment() throws Exception {
        var ready = new CountDownLatch(1);
        var attempts = List.of(start(""), start(""), start(""), start(""));

        List<HttpResponse<String>> responses = new ArrayList<>();
        try (var threads = Executors.newVirtualThreadPerTaskExecutor()) {
            var logins = attempts.stream()
                    .map(attempt -> threads.submit((Callable<HttpResponse<String>>) () -> {
                        ready.await();
                        return finish(attempt, GOOGLE.approve(attempt.loginPage(), user()));
                    }))
                    .toList();
            ready.countDown();

            for (var login : logins) {
                responses.add(login.get());
            }
        }

        assertThat(responses)
                .allSatisfy(response -> assertThat(location(response)).hasToString(LOGIN_PAGE));
        assertThat(countAccounts(email)).isEqualTo(1);
    }

    // Two tabs of the same user. The second one looks for the Google ID a moment before the first one saves it.
    @Test
    void acceptsAGoogleIdThatWasConnectedAMomentAgo() throws Exception {
        var accountId = createAccount(email, true);
        var attempt = start("");
        var code = GOOGLE.approve(attempt.loginPage(), user());

        try (var threads = Executors.newVirtualThreadPerTaskExecutor()) {
            var login = transaction.execute(_ -> {
                jdbc.sql("UPDATE accounts SET google_id = ? WHERE id = ?")
                        .params(googleId, accountId)
                        .update();

                var waitingLogin = threads.submit(() -> finish(attempt, code));
                await().until(this::someoneWaitsForAnAccount);

                return waitingLogin;
            });

            assertThat(location(login.get())).hasToString(LOGIN_PAGE);
            assertThat(whoAmI(login.get())).isEqualTo(accountId.toString());
        }
    }

    // Logins that did not come from Google

    @Test
    void sendsTheUserBackAfterCancelling() throws Exception {
        var attempt = start("");

        var response = get(CALLBACK + "?error=access_denied&state=" + attempt.encodedState(), attempt.session());

        assertRefused(response, "GOOGLE_LOGIN_CANCELLED");
    }

    @Test
    void keepsTextFromTheAddressOutOfTheLogs(CapturedOutput output) throws Exception {
        var attempt = start("");

        var response = get(CALLBACK + "?error=false-log-line&state=" + attempt.encodedState(), attempt.session());

        assertRefused(response, "GOOGLE_LOGIN_FAILED");
        assertThat(output).doesNotContain("false-log-line");
    }

    @Test
    void refusesALoginThatStartedInAnotherBrowser() throws Exception {
        var attempt = start("");
        var code = GOOGLE.approve(attempt.loginPage(), user());

        assertRefused(finish(new Attempt(attempt.loginPage(), ""), code), "GOOGLE_LOGIN_FAILED");
        assertRefused(finish(new Attempt(attempt.loginPage(), start("").session()), code), "GOOGLE_LOGIN_FAILED");
        assertThat(countAccounts(email)).isZero();
    }

    @Test
    void acceptsEachAnswerOnlyOnce() throws Exception {
        var attempt = start("");
        var code = GOOGLE.approve(attempt.loginPage(), user());

        assertThat(location(finish(attempt, code))).hasToString(LOGIN_PAGE);
        assertRefused(finish(attempt, code), "GOOGLE_LOGIN_FAILED");
    }

    @Test
    void refusesACodeThatGoogleDoesNotKnow() throws Exception {
        assertRefused(finish(start(""), "unknown"), "GOOGLE_LOGIN_FAILED");
    }

    @Test
    void refusesAFalseSignature() throws Exception {
        var attempt = start("");
        var code = GOOGLE.approveWithAFalseSignature(attempt.loginPage(), user());

        assertRefused(finish(attempt, code), "GOOGLE_LOGIN_FAILED");
        assertThat(countAccounts(email)).isZero();
    }

    @ParameterizedTest
    @CsvSource({"nonce, another-login", "aud, another-app", "iss, https://another.example"})
    void refusesAnAnswerForSomethingElse(String claim, String value) throws Exception {
        assertRefused(logIn(user(claim, value)), "GOOGLE_LOGIN_FAILED");
        assertThat(countAccounts(email)).isZero();
    }

    @Test
    void refusesAnOldAnswer() throws Exception {
        var user = user("iat", Date.from(Instant.now().minusSeconds(7200)));
        user.put("exp", Date.from(Instant.now().minusSeconds(3600)));

        assertRefused(logIn(user), "GOOGLE_LOGIN_FAILED");
    }

    @Test
    void sendsTheUserBackWhenTheAddressIsOpenedDirectly() throws Exception {
        assertRefused(get(CALLBACK, ""), "GOOGLE_LOGIN_FAILED");
    }

    @ParameterizedTest
    @ValueSource(strings = {START, CALLBACK})
    void acceptsOnlyGet(String path) throws Exception {
        var request = HttpRequest.newBuilder(uri(path)).POST(BodyPublishers.noBody());

        assertThat(client.send(request.build(), BodyHandlers.ofString()).statusCode())
                .isEqualTo(403);
    }

    // The session

    @ParameterizedTest
    @ValueSource(strings = {"", "?keepLoggedIn=false", "?keepLoggedIn=yes"})
    void endsWithTheBrowserByDefault(String choice) throws Exception {
        var response = logIn(choice, user());

        var session = cookie(response, SESSION_COOKIE).orElseThrow();
        assertThat(session)
                .contains("; Path=/", "; HttpOnly", "; Secure", "; SameSite=Lax")
                .doesNotContain("Max-Age", "Expires");
        assertThat(secondsWithoutUse(session)).isEqualTo(ONE_DAY);
    }

    @Test
    void staysLoggedInForThirtyDaysWhenTheUserWantsIt() throws Exception {
        var response = logIn("?keepLoggedIn=true", user());

        var session = cookie(response, SESSION_COOKIE).orElseThrow();
        assertThat(session).contains("; Max-Age=" + THIRTY_DAYS);
        assertThat(secondsWithoutUse(session)).isEqualTo(THIRTY_DAYS);
    }

    @Test
    void usesTheChoiceOfTheLastTry() throws Exception {
        var first = start("?keepLoggedIn=true");
        var second = attempt(get(START, first.session()), first.session());

        var response = finish(second, GOOGLE.approve(second.loginPage(), user()));

        assertThat(cookie(response, SESSION_COOKIE).orElseThrow()).doesNotContain("Max-Age");
    }

    // The page that the user wanted to open. The login page checks it, so we only pass it on.

    @ParameterizedTest
    @CsvSource({
        "%2Fnotes%2F5%3Ftag%3Da%2526b, %2Fnotes%2F5%3Ftag%3Da%2526b",
        "https%3A%2F%2Fanother.example, https%3A%2F%2Fanother.example",
        "%2F%0D%0ASet-Cookie%3A%20a%3Db, %2F%0D%0ASet-Cookie%3A%20a%3Db",
        "%2F%26error%3DGOOGLE_LOGIN_OFF%23a, %2F%26error%3DGOOGLE_LOGIN_OFF%23a"
    })
    void givesThePageThatTheUserWantedToTheLoginPage(String next, String expected) throws Exception {
        var response = logIn("?keepLoggedIn=true&next=" + next, user());

        assertThat(location(response)).hasToString(LOGIN_PAGE + "?next=" + expected);
        assertThat(cookie(response, SESSION_COOKIE).orElseThrow()).contains("; Max-Age=" + THIRTY_DAYS);
    }

    @Test
    void remembersThePageWhenTheUserCancels() throws Exception {
        var attempt = start("?next=%2Fnotes");

        var response = get(CALLBACK + "?error=access_denied&state=" + attempt.encodedState(), attempt.session());

        assertThat(location(response)).hasToString(LOGIN_PAGE + "?error=GOOGLE_LOGIN_CANCELLED&next=%2Fnotes");
    }

    @Test
    void forgetsThePageOfAnEarlierTry() throws Exception {
        var first = start("?next=%2Fnotes");
        var second = attempt(get(START, first.session()), first.session());

        var response = finish(second, GOOGLE.approve(second.loginPage(), user()));

        assertThat(location(response)).hasToString(LOGIN_PAGE);
    }

    @Test
    void startsANewSession() throws Exception {
        var attempt = start("");

        var response = finish(attempt, GOOGLE.approve(attempt.loginPage(), user()));

        assertThat(session(response)).isNotEqualTo(attempt.session());
        assertThat(get(WHO_AM_I, attempt.session()).statusCode()).isEqualTo(401);
        assertThat(cookie(response, "XSRF-TOKEN")).isPresent();
    }

    @Test
    void keepsTheCurrentLoginWhenTheUserCancels() throws Exception {
        var session = session(logIn(user()));
        var attempt = attempt(get(START, session), session);

        get(CALLBACK + "?error=access_denied&state=" + attempt.encodedState(), session);

        assertThat(get(WHO_AM_I, session).statusCode()).isEqualTo(200);
        assertThat(secondsWithoutUse(session)).isEqualTo(ONE_DAY);
    }

    @Test
    void savesOnlyTheAccountId() throws Exception {
        var accountId = whoAmI(logIn(user()));

        var saved = jdbc.sql("""
                        SELECT a.attribute_bytes FROM spring_session_attributes a
                        JOIN spring_session s ON s.primary_id = a.session_primary_id
                        WHERE s.principal_name = ?
                        """).param(accountId).query(byte[].class).list();

        assertThat(saved)
                .singleElement()
                .satisfies(bytes -> assertThat(new String(bytes, StandardCharsets.ISO_8859_1))
                        .contains(accountId)
                        .doesNotContain(email, googleId, "secret-"));
    }

    @Test
    void savesNothingAboutSomeoneWhoMayNotLogIn() throws Exception {
        createAccount(email, true);
        delete(email);
        var attempt = start("");

        assertRefused(finish(attempt, GOOGLE.approve(attempt.loginPage(), user())), "ACCOUNT_DELETED");

        var saved = jdbc.sql("""
                        SELECT count(*) FROM spring_session_attributes a
                        JOIN spring_session s ON s.primary_id = a.session_primary_id
                        WHERE s.session_id = ?
                        """)
                .param(sessionId(attempt.session()))
                .query(Integer.class)
                .single();
        assertThat(saved).isZero();
    }

    @Test
    void keepsSecretsAndPeopleOutOfTheLogs(CapturedOutput output) throws Exception {
        logIn(user());
        logIn(user("nonce", "another-login"));
        logIn(user("sub", "another-" + googleId));

        assertThat(output)
                .contains("Google login failed")
                .doesNotContain(
                        FakeGoogle.CLIENT_SECRET,
                        FakeGoogle.ACCESS_TOKEN,
                        FakeGoogle.REFRESH_TOKEN,
                        "secret-code-",
                        email,
                        googleId);
    }

    // Rate limits

    @ParameterizedTest
    @CsvSource({START + ", google-login", CALLBACK + ", google-login-callback"})
    void limitsTriesFromOneAddress(String path, String limit) throws Exception {
        var address = AccountTestConfiguration.newAddress();

        limits.leave(1, new RateLimit(limit, 100, Duration.ofHours(1)), address);

        assertThat(location(get(path, "", address))).asString().doesNotContain("TOO_MANY_REQUESTS");

        assertRefused(get(path, "", address), "TOO_MANY_REQUESTS");
        assertThat(location(get(path, ""))).asString().doesNotContain("TOO_MANY_REQUESTS");
    }

    // The photo of the Google account

    @Test
    void showsTheGooglePhotoButSavesNothing() throws Exception {
        GOOGLE.addPhoto("/photos/" + googleId + "=s512-c", TestPictures.draw("jpeg", 512, 512, Color.BLUE));

        var session = session(logIn(user("picture", GOOGLE.address("/photos/" + googleId + "=s96-c"))));

        assertThat(get(ME, session).body()).contains("\"hasGooglePhoto\":true", "\"photoUrl\":null");
        assertThat(googlePhoto(session)).satisfies(photo -> {
            assertThat(photo.statusCode()).isEqualTo(200);
            assertThat(photo.headers().firstValue("Content-Type")).hasValue("image/jpeg");
            assertThat(photo.headers().firstValue("Cache-Control").orElseThrow())
                    .contains("no-store");
            assertThat(TestPictures.read(photo.body()).getWidth()).isEqualTo(512);
        });
        assertThat(account(email)).containsEntry("photo_id", null);
    }

    @Test
    void takesTheSmallGooglePhotoWhenThereIsNoLargeOne() throws Exception {
        GOOGLE.addPhoto("/photos/" + googleId + "=s96-c", TestPictures.draw("jpeg", 96, 96, Color.BLUE));

        var session = session(logIn(user("picture", GOOGLE.address("/photos/" + googleId + "=s96-c"))));

        assertThat(TestPictures.read(googlePhoto(session).body()).getWidth()).isEqualTo(96);
    }

    @Test
    void aLoginWithoutAPhotoWorks() throws Exception {
        var session = session(logIn(user()));

        assertThat(get(ME, session).body()).contains("\"hasGooglePhoto\":false");
        assertThat(googlePhoto(session).statusCode()).isEqualTo(404);
    }

    /** Otherwise our server would open any address for somebody else, also one inside our own network. */
    @ParameterizedTest
    @ValueSource(strings = {"http://localhost:1/photos/a=s96-c", "https://example.com/a.jpg", "file:///etc/passwd", ""})
    void ignoresAPhotoFromAnotherAddress(String address) throws Exception {
        var session = session(logIn(user("picture", address)));

        assertThat(get(ME, session).body()).contains("\"hasGooglePhoto\":false");
        assertThat(googlePhoto(session).statusCode()).isEqualTo(404);
    }

    @Test
    void doesNotFollowGoogleToAnotherAddress() throws Exception {
        GOOGLE.addPhoto("/photos/" + googleId, TestPictures.draw("jpeg", 96, 96, Color.BLUE));

        var session = session(logIn(user("picture", GOOGLE.address("/moved/" + googleId))));

        assertThat(googlePhoto(session).statusCode()).isEqualTo(404);
    }

    @Test
    void refusesAGooglePhotoThatIsTooLargeOrNoPicture() throws Exception {
        GOOGLE.addPhoto("/photos/" + googleId, new byte[5 * 1024 * 1024 + 1]);
        GOOGLE.addPhoto("/photos/text-" + googleId, "not a picture".getBytes(StandardCharsets.UTF_8));

        var tooLarge = session(logIn(user("picture", GOOGLE.address("/photos/" + googleId))));
        var noPicture = session(logIn(user("picture", GOOGLE.address("/photos/text-" + googleId))));

        assertThat(googlePhoto(tooLarge).statusCode()).isEqualTo(404);
        assertThat(googlePhoto(noPicture).statusCode()).isEqualTo(400);
    }

    @Test
    void neverWritesTheAddressOfAPhotoToTheLogs(CapturedOutput output) throws Exception {
        var session = session(logIn(user("picture", GOOGLE.address("/photos/private-" + googleId))));

        assertThat(googlePhoto(session).statusCode()).isEqualTo(404);

        assertThat(output).doesNotContain("private-" + googleId);
    }

    // Helpers

    private HttpResponse<byte[]> googlePhoto(String session) throws Exception {
        var request = HttpRequest.newBuilder(uri(ME + "/google-photo"))
                .header("Cookie", session)
                .build();

        return client.send(request, BodyHandlers.ofByteArray());
    }

    private Map<String, Object> user() {
        return new HashMap<>(Map.of("sub", googleId, "email", email, "email_verified", true, "name", "Raj"));
    }

    private Map<String, Object> user(String claim, Object value) {
        var user = user();
        user.put(claim, value);

        return user;
    }

    private HttpResponse<String> logIn(Map<String, Object> user) throws Exception {
        return logIn("", user);
    }

    private HttpResponse<String> logIn(String choice, Map<String, Object> user) throws Exception {
        var attempt = start(choice);

        return finish(attempt, GOOGLE.approve(attempt.loginPage(), user));
    }

    private Attempt start(String choice) throws Exception {
        var response = get(START + choice, "");

        return attempt(response, session(response));
    }

    private static Attempt attempt(HttpResponse<String> response, String session) {
        return new Attempt(location(response), session);
    }

    private HttpResponse<String> finish(Attempt attempt, String code) throws Exception {
        return get(CALLBACK + "?code=" + code + "&state=" + attempt.encodedState(), attempt.session());
    }

    private void assertRefused(HttpResponse<String> response, String code) throws Exception {
        assertThat(response.statusCode()).isEqualTo(302);
        assertThat(location(response)).hasToString(LOGIN_PAGE + "?error=" + code);

        // Nobody is logged in.
        assertThat(get(WHO_AM_I, cookie(response, SESSION_COOKIE).orElse("")).statusCode())
                .isEqualTo(401);
    }

    private UUID createAccount(String email, boolean isConfirmed) {
        return jdbc.sql("""
                        INSERT INTO accounts (email, name, password_hash, email_verified_at)
                        VALUES (?, 'Old name', 'old-hash', CASE WHEN ? THEN now() END) RETURNING id
                        """).params(email, isConfirmed).query(UUID.class).single();
    }

    private void delete(String email) {
        jdbc.sql("UPDATE accounts SET deleted_at = now() WHERE email = ?")
                .param(email)
                .update();
    }

    private Map<String, Object> account(String email) {
        return jdbc.sql("SELECT * FROM accounts WHERE email = ?")
                .param(email)
                .query()
                .singleRow();
    }

    /** What the owner sees in the security history, oldest first. */
    private List<String> historyOf(String email) {
        return jdbc.sql("""
                        SELECT kind FROM security_events
                        WHERE account_id = (SELECT id FROM accounts WHERE email = ?) ORDER BY id
                        """).param(email).query(String.class).list();
    }

    private int countAccounts(String email) {
        return jdbc.sql("SELECT count(*) FROM accounts WHERE email = ?")
                .param(email)
                .query(Integer.class)
                .single();
    }

    private int secondsWithoutUse(String sessionCookie) {
        return jdbc.sql("SELECT max_inactive_interval FROM spring_session WHERE session_id = ?")
                .param(sessionId(sessionCookie))
                .query(Integer.class)
                .single();
    }

    private static String sessionId(String sessionCookie) {
        var value = sessionCookie.split(";")[0].substring(SESSION_COOKIE.length() + 1);

        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
    }

    private boolean someoneWaitsForAnAccount() {
        return jdbc.sql("""
                        SELECT count(*) FROM pg_stat_activity
                        WHERE wait_event_type = 'Lock' AND query LIKE '%accounts%'
                        """).query(Integer.class).single() > 0;
    }

    private String whoAmI(HttpResponse<String> response) throws Exception {
        return get(WHO_AM_I, session(response)).body();
    }

    private HttpResponse<String> get(String path, String cookie) throws Exception {
        return get(path, cookie, AccountTestConfiguration.newAddress());
    }

    private HttpResponse<String> get(String path, String cookie, String address) throws Exception {
        var request = HttpRequest.newBuilder(uri(path)).header("X-Forwarded-For", address);

        if (!cookie.isEmpty()) {
            request.header("Cookie", cookie.split(";")[0]);
        }

        return client.send(request.build(), BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private static URI location(HttpResponse<String> response) {
        return URI.create(response.headers().firstValue("Location").orElseThrow());
    }

    private static String session(HttpResponse<String> response) {
        return cookie(response, SESSION_COOKIE).orElseThrow().split(";")[0];
    }

    private static Optional<String> cookie(HttpResponse<String> response, String name) {
        return response.headers().allValues("Set-Cookie").stream()
                .filter(cookie -> cookie.startsWith(name + "="))
                .reduce((_, last) -> last);
    }

    /** A login that waits for the user on Google's page. */
    private record Attempt(URI loginPage, String session) {

        String encodedState() {
            return URLEncoder.encode(FakeGoogle.parameters(loginPage).get("state"), StandardCharsets.UTF_8);
        }
    }

    @RestController
    static class WhoAmIController {

        @GetMapping(WHO_AM_I)
        String whoAmI(@AuthenticationPrincipal UUID accountId) {
            return accountId.toString();
        }
    }
}
