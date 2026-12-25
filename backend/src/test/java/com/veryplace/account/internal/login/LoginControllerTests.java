package com.veryplace.account.internal.login;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

/** Uses a real server, because simulated requests skip the cookies. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, LoginControllerTests.WhoAmIController.class
})
// Lets each test choose its own network address.
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "FORWARD_HEADERS_STRATEGY=native")
@ExtendWith(OutputCaptureExtension.class)
class LoginControllerTests {

    private static final String LOG_IN = "/api/v1/auth/login";
    private static final String LOG_OUT = "/api/v1/auth/logout";
    private static final String WHO_AM_I = "/test/who-am-i";

    private static final String SESSION_COOKIE = "__Host-session";
    private static final String CSRF_COOKIE = "XSRF-TOKEN";
    private static final String CSRF_TOKEN = "11111111-1111-1111-1111-111111111111";

    private static final String PASSWORD = "correct horse battery";
    private static final int ONE_DAY = 24 * 60 * 60;
    private static final int THIRTY_DAYS = 30 * ONE_DAY;

    // A new email and address for each test, because these tests really save their accounts and tries.
    private final String email = UUID.randomUUID() + "@example.com";
    private final String address = newAddress();
    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    int port;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JsonMapper json;

    @MockitoSpyBean
    PasswordEncoder passwordEncoder;

    // Login

    @Test
    void logsInWithTheRightPassword() throws Exception {
        var accountId = createAccount(email);

        var response = logIn(email, PASSWORD);

        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(response.body()).isEmpty();
        assertThat(whoAmI(session(response))).isEqualTo(accountId.toString());
    }

    @Test
    void acceptsTheEmailInAnyLetterCaseAndWithSpaces() throws Exception {
        createAccount(email);

        assertThat(logIn("  " + email.toUpperCase() + " ", PASSWORD).statusCode())
                .isEqualTo(204);
    }

    @Test
    void savesOnlyTheAccountId() throws Exception {
        var accountId = createAccount(email);

        logIn(email, PASSWORD);

        var saved =
                jdbc.sql("""
                        SELECT a.attribute_bytes FROM spring_session_attributes a
                        JOIN spring_session s ON s.primary_id = a.session_primary_id
                        WHERE s.principal_name = ?
                        """).param(accountId.toString()).query(byte[].class).list();

        assertThat(saved)
                .singleElement()
                .satisfies(bytes -> assertThat(new String(bytes, StandardCharsets.ISO_8859_1))
                        .contains(accountId.toString())
                        .doesNotContain(email, "bcrypt", PASSWORD));
    }

    @Test
    void givesTheSameAnswerForEveryWrongLogin() throws Exception {
        createAccount(email);

        var deleted = UUID.randomUUID() + "@example.com";
        createAccount(deleted);
        // Longer ago than the time to restore it. See AccountRestoreTests for the days before.
        jdbc.sql("UPDATE accounts SET deleted_at = now() - interval '31 days' WHERE email = ?")
                .param(deleted)
                .update();

        var googleOnly = UUID.randomUUID() + "@example.com";
        createAccount(googleOnly);
        jdbc.sql("UPDATE accounts SET password_hash = NULL WHERE email = ?")
                .param(googleOnly)
                .update();

        var unknown = UUID.randomUUID() + "@example.com";
        clearInvocations(passwordEncoder);

        var answers = List.of(
                logIn(email, "wrong password"),
                logIn(unknown, PASSWORD),
                logIn(deleted, PASSWORD),
                logIn(googleOnly, PASSWORD));

        assertThat(answers).allSatisfy(answer -> {
            assertProblem(answer, 400, "WRONG_LOGIN");
            assertThat(answer.body()).isEqualTo(answers.getFirst().body());
            assertThat(cookie(answer, SESSION_COOKIE)).isEmpty();
        });

        // The slow step runs every time, so the time of the answer shows nothing.
        verify(passwordEncoder, times(4)).matches(any(), any());
    }

    @Test
    void asksToConfirmTheEmailOnlyAfterTheRightPassword() throws Exception {
        createAccount(email);
        jdbc.sql("UPDATE accounts SET email_verified_at = NULL WHERE email = ?")
                .param(email)
                .update();

        var wrong = logIn(email, "wrong password");
        var right = logIn(email, PASSWORD);

        assertProblem(wrong, 400, "WRONG_LOGIN");
        assertProblem(right, 403, "EMAIL_NOT_CONFIRMED");
        assertThat(cookie(right, SESSION_COOKIE)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"not-an-email, " + PASSWORD + ", email", "raj@example.com, '', password"})
    void refusesWrongFields(String email, String password, String wrongField) throws Exception {
        var response = logIn(email, password);

        assertProblem(response, 400, "VALIDATION_FAILED");
        assertThat(JsonPath.<List<String>>read(response.body(), "$.errors[*].field"))
                .containsExactly(wrongField);
    }

    @Test
    void keepsThePasswordOutOfTheLogs(CapturedOutput output) throws Exception {
        createAccount(email);

        logIn(email, PASSWORD);
        logIn(email, "my-wrong-secret");
        send("POST", LOG_IN, "{\"email\":\"" + email + "\",\"password\":\"my-broken-secret\"", newAddress());

        assertThat(output).doesNotContain(PASSWORD, "my-wrong-secret", "my-broken-secret");
    }

    // The session

    @Test
    void endsWithTheBrowserByDefault() throws Exception {
        createAccount(email);

        var withoutTheChoice = send("POST", LOG_IN, json(Map.of("email", email, "password", PASSWORD)), newAddress());
        var turnedOff = logIn(email, PASSWORD, false, "");

        assertThat(List.of(withoutTheChoice, turnedOff)).allSatisfy(response -> {
            assertThat(cookie(response, SESSION_COOKIE).orElseThrow())
                    .contains("; Path=/", "; HttpOnly", "; Secure", "; SameSite=Lax")
                    .doesNotContain("Max-Age", "Expires", "Domain");
        });
        assertThat(secondsWithoutUse()).containsOnly(ONE_DAY);
    }

    @Test
    void staysLoggedInForThirtyDaysWhenTheUserWantsIt() throws Exception {
        createAccount(email);

        var response = logIn(email, PASSWORD, true, "");

        assertThat(cookie(response, SESSION_COOKIE).orElseThrow())
                .contains("; Max-Age=" + THIRTY_DAYS, "; Path=/", "; HttpOnly", "; Secure", "; SameSite=Lax");
        assertThat(secondsWithoutUse()).containsExactly(THIRTY_DAYS);
    }

    @Test
    void endsTheOldSessionOfThisBrowserAtLogin() throws Exception {
        var other = UUID.randomUUID() + "@example.com";
        createAccount(other);
        var accountId = createAccount(email);
        var oldSession = session(logIn(other, PASSWORD));

        var newSession = session(logIn(email, PASSWORD, false, oldSession));

        assertThat(newSession).isNotEqualTo(oldSession);
        assertThat(whoAmI(newSession)).isEqualTo(accountId.toString());
        assertThat(get(WHO_AM_I, oldSession).statusCode()).isEqualTo(401);
    }

    @Test
    void neverUsesASessionIdThatSomeoneElseChose() throws Exception {
        createAccount(email);
        var chosen = SESSION_COOKIE + "=MTExMTExMTEtMTExMS0xMTExLTExMTEtMTExMTExMTExMTEx";

        var session = session(logIn(email, PASSWORD, false, chosen));

        assertThat(session).isNotEqualTo(chosen);
        assertThat(get(WHO_AM_I, chosen).statusCode()).isEqualTo(401);
    }

    @Test
    void keepsTheLoginsOnOtherDevices() throws Exception {
        createAccount(email);

        var phone = session(logIn(email, PASSWORD));
        var laptop = session(logIn(email, PASSWORD));

        logOut(laptop);

        assertThat(get(WHO_AM_I, phone).statusCode()).isEqualTo(200);
        assertThat(get(WHO_AM_I, laptop).statusCode()).isEqualTo(401);
    }

    @Test
    void givesANewCsrfTokenAtLoginAndLogout() throws Exception {
        createAccount(email);

        var login = logIn(email, PASSWORD);
        var logout = logOut(session(login));

        var tokens = List.of(csrfToken(login), csrfToken(logout));
        assertThat(tokens).doesNotHaveDuplicates().doesNotContain(CSRF_TOKEN);
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST " + LOG_IN, "POST " + LOG_OUT})
    void needsTheCsrfToken(String address) throws Exception {
        var parts = address.split(" ");
        createAccount(email);

        var request = HttpRequest.newBuilder(uri(parts[1]))
                .header("Content-Type", "application/json")
                .method(parts[0], BodyPublishers.ofString(json(Map.of("email", email, "password", PASSWORD))));

        assertProblem(client.send(request.build(), BodyHandlers.ofString()), 403, "FORBIDDEN");
    }

    @Test
    void asksToLogInAgainWhenAnOldSessionCannotBeUsed() throws Exception {
        createAccount(email);
        var otherText = session(logIn(email, PASSWORD));
        jdbc.sql("""
                        UPDATE spring_session_attributes SET attribute_bytes = decode('ACED000574000568656C6C6F', 'hex')
                        WHERE session_primary_id IN (SELECT primary_id FROM spring_session WHERE principal_name = ?)
                        """).param(accountId()).update();

        assertThat(get(WHO_AM_I, otherText).statusCode()).isEqualTo(401);
        // The user can still leave and come back.
        assertThat(logOut(otherText).statusCode()).isEqualTo(204);
        assertThat(logIn(email, PASSWORD, false, otherText).statusCode()).isEqualTo(204);
    }

    @Test
    void ignoresUnreadableExtraDataInASession() throws Exception {
        createAccount(email);
        var session = session(logIn(email, PASSWORD));
        jdbc.sql("""
                        INSERT INTO spring_session_attributes (session_primary_id, attribute_name, attribute_bytes)
                        SELECT primary_id, 'SPRING_SECURITY_CONTEXT', 'broken'::bytea FROM spring_session
                        WHERE principal_name = ?
                        """).param(accountId()).update();

        assertThat(get(WHO_AM_I, session).statusCode()).isEqualTo(200);
    }

    // Logout

    @Test
    void logsOutAtOnce() throws Exception {
        createAccount(email);
        var session = session(logIn(email, PASSWORD, true, ""));

        var response = logOut(session);

        assertThat(response.statusCode()).isEqualTo(204);
        assertThat(cookie(response, SESSION_COOKIE).orElseThrow())
                .startsWith(SESSION_COOKIE + "=;")
                .contains("; Max-Age=0");
        assertThat(secondsWithoutUse()).isEmpty();
        assertThat(get(WHO_AM_I, session).statusCode()).isEqualTo(401);
    }

    @Test
    void logsOutWithoutAnErrorWhenNobodyIsLoggedIn() throws Exception {
        createAccount(email);
        var ended = session(logIn(email, PASSWORD));
        logOut(ended);

        assertThat(logOut(ended).statusCode()).isEqualTo(204);
        assertThat(logOut("").statusCode()).isEqualTo(204);
    }

    // Rate limits

    @Test
    void stopsGuessingThePasswordOfOneAccount() throws Exception {
        createAccount(email);

        for (int i = 0; i < 10; i++) {
            // A different letter case is still the same account.
            var typed = i % 2 == 0 ? email : email.toUpperCase();
            assertProblem(logInFrom(address, typed, "wrong " + i), 400, "WRONG_LOGIN");
        }
        clearInvocations(passwordEncoder);

        var refused = logInFrom(address, email, PASSWORD);

        assertProblem(refused, 429, "TOO_MANY_REQUESTS");
        assertThat(refused.headers().firstValue("Retry-After")).isPresent();
        verify(passwordEncoder, never()).matches(any(), any());

        // The owner can still log in from another place.
        assertThat(logInFrom(newAddress(), email, PASSWORD).statusCode()).isEqualTo(204);
    }

    @Test
    void limitsLoginsFromOneAddress() throws Exception {
        createAccount(email);

        // Skips the slow password check, so 100 tries are quick.
        doReturn(false).when(passwordEncoder).matches(any(), any());
        for (int i = 0; i < 100; i++) {
            assertProblem(logInFrom(address, i + "-" + email, "wrong password"), 400, "WRONG_LOGIN");
        }
        reset(passwordEncoder);

        assertProblem(logInFrom(address, email, PASSWORD), 429, "TOO_MANY_REQUESTS");
        assertThat(logInFrom(newAddress(), email, PASSWORD).statusCode()).isEqualTo(204);
    }

    // Helpers

    private UUID createAccount(String email) {
        return jdbc.sql("""
                        INSERT INTO accounts (email, name, password_hash, email_verified_at)
                        VALUES (?, 'Raj', ?, now()) RETURNING id
                        """)
                .params(email, passwordEncoder.encode(PASSWORD))
                .query(UUID.class)
                .single();
    }

    private String accountId() {
        return jdbc.sql("SELECT id FROM accounts WHERE email = ?")
                .param(email)
                .query(UUID.class)
                .single()
                .toString();
    }

    private List<Integer> secondsWithoutUse() {
        return jdbc.sql("SELECT max_inactive_interval FROM spring_session WHERE principal_name = ?")
                .param(accountId())
                .query(Integer.class)
                .list();
    }

    private HttpResponse<String> logIn(String email, String password) throws Exception {
        return logIn(email, password, false, "");
    }

    private HttpResponse<String> logIn(String email, String password, boolean keepLoggedIn, String session)
            throws Exception {

        var body = Map.of("email", email, "password", password, "keepLoggedIn", keepLoggedIn);

        return send("POST", LOG_IN, json(body), newAddress(), session);
    }

    private HttpResponse<String> logInFrom(String address, String email, String password) throws Exception {
        return send("POST", LOG_IN, json(Map.of("email", email, "password", password)), address);
    }

    private HttpResponse<String> logOut(String session) throws Exception {
        return send("POST", LOG_OUT, "", newAddress(), session);
    }

    private String whoAmI(String session) throws Exception {
        return get(WHO_AM_I, session).body().replace("\"", "");
    }

    private HttpResponse<String> get(String path, String session) throws Exception {
        return send("GET", path, "", newAddress(), session);
    }

    private HttpResponse<String> send(String method, String path, String body, String address, String... cookies)
            throws Exception {

        var request = HttpRequest.newBuilder(uri(path))
                .method(method, BodyPublishers.ofString(body))
                .header("Content-Type", "application/json")
                .header("X-Forwarded-For", address)
                .header("X-XSRF-TOKEN", CSRF_TOKEN)
                .header("Cookie", CSRF_COOKIE + "=" + CSRF_TOKEN + "; " + String.join("; ", cookies));

        return client.send(request.build(), BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }

    private String json(Object value) {
        return json.writeValueAsString(value);
    }

    /** Not a private address, because the server takes those for our own proxies. */
    private static String newAddress() {
        return AccountTestConfiguration.newAddress().replaceFirst("10", "203");
    }

    private static Optional<String> cookie(HttpResponse<String> response, String name) {
        return response.headers().allValues("Set-Cookie").stream()
                .filter(cookie -> cookie.startsWith(name + "="))
                .findFirst();
    }

    /** Only the name and value, as the browser sends them back. */
    private static String session(HttpResponse<String> response) {
        return cookie(response, SESSION_COOKIE).orElseThrow().split(";")[0];
    }

    private static String csrfToken(HttpResponse<String> response) {
        return cookie(response, CSRF_COOKIE).orElseThrow().split("[=;]")[1];
    }

    private static void assertProblem(HttpResponse<String> response, int status, String code) {
        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(JsonPath.<String>read(response.body(), "$.code")).isEqualTo(code);
    }

    @RestController
    static class WhoAmIController {

        @GetMapping("/test/who-am-i")
        UUID whoAmI(@AuthenticationPrincipal UUID accountId) {
            return accountId;
        }
    }
}
