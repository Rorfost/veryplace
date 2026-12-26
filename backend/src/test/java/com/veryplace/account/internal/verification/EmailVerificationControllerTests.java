package com.veryplace.account.internal.verification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.email.EmailMessage;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class})
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class EmailVerificationControllerTests {

    private static final String ACCOUNTS = "/api/v1/auth/signup";
    private static final String NEW_LINK = "/api/v1/auth/resend-verification";
    private static final String CONFIRM = "/api/v1/auth/verify-email";

    private static final String LINK_START = "http://localhost:3000/confirm-email#token=";
    private static final String PASSWORD = "correct horse battery";
    private static final String OTHER_PASSWORD = "another good password";

    // A new email for each test, because these tests really save their accounts.
    private final String email = UUID.randomUUID() + "@example.com";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TransactionTemplate transaction;

    @Autowired
    JsonMapper json;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    FakeEmailSender emails;

    // Sign-up

    @Test
    void sendsALinkAfterSignUp() throws Exception {
        signUp("Raj", PASSWORD);

        var message = onlyEmail();

        assertThat(message.subject()).isEqualTo("Confirm your email");
        assertThat(message.button().address()).matches(LINK_START + "[A-Za-z0-9_-]{43}");
    }

    // Anyone can type any name and any email. Our emails must not carry a stranger's text.
    @Test
    void doesNotPutTheNameInTheEmail() throws Exception {
        signUp("Win money at evil.example", PASSWORD);

        assertThat(onlyEmail().paragraphs()).noneMatch(text -> text.contains("evil.example"));
    }

    @Test
    void savesOnlyAHashOfTheCodeForOneDay() throws Exception {
        signUp("Raj", PASSWORD);

        var token = tokenIn(onlyEmail());
        var hash = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));

        assertThat(verification()).containsEntry("token_hash", hash);
        assertThat(jdbc.sql("""
                        SELECT expires_at - v.created_at = interval '24 hours'
                        FROM email_verifications v JOIN accounts a ON a.id = v.account_id WHERE email = ?
                        """).param(email).query(Boolean.class).single()).isTrue();
    }

    @Test
    void newestSignUpReplacesTheNameAndPassword() throws Exception {
        signUp("First", OTHER_PASSWORD);
        var token = tokenIn(onlyEmail());

        signUp("Second", PASSWORD);

        assertThat(account()).containsEntry("name", "Second");
        confirm(token, OTHER_PASSWORD).andExpect(jsonPath("$.code").value("WRONG_PASSWORD"));
        confirm(token, PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void sendsANewLinkForANewSignUp() throws Exception {
        signUp("First", PASSWORD);
        var oldToken = tokenIn(onlyEmail());
        oneMinutePasses();

        signUp("Second", PASSWORD);

        var newToken = tokenIn(emailNumber(2));
        confirm(oldToken, PASSWORD).andExpect(jsonPath("$.code").value("INVALID_VERIFICATION_LINK"));
        confirm(newToken, PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void tellsTheOwnerWhenSomeoneSignsUpAgain() throws Exception {
        createConfirmedAccount();
        var before = account();

        signUp("Someone else", OTHER_PASSWORD).andExpect(content().string(""));

        var message = emailNumber(2);
        assertThat(message.subject()).isEqualTo("You already have an account");
        assertThat(message.button().address()).isEqualTo("http://localhost:3000/login");
        assertThat(account()).isEqualTo(before);
    }

    @Test
    void sendsNothingForAnAccountThatWasDeletedLongAgo() throws Exception {
        createConfirmedAccount();
        deleteAccountLongAgo();
        var before = account();

        signUp("Raj", OTHER_PASSWORD).andExpect(content().string(""));

        staysAt(1);
        assertThat(account()).isEqualTo(before);
    }

    // Without a lock, this sign-up could give a stranger's password to an account that was just confirmed.
    @Test
    void doesNotChangeAnAccountThatIsConfirmedAtTheSameMoment() throws Exception {
        signUp("Raj", PASSWORD);
        onlyEmail();
        var stranger = new CompletableFuture<ResultActions>();

        transaction.executeWithoutResult(_ -> {
            jdbc.sql("UPDATE accounts SET email_verified_at = now() WHERE email = ?")
                    .param(email)
                    .update();

            stranger.completeAsync(() -> unchecked(() -> signUp("Stranger", OTHER_PASSWORD)));
            await().until(this::someoneWaitsForTheDatabase);
        });

        stranger.get().andExpect(status().isAccepted());

        assertThat(account()).containsEntry("name", "Raj");
        assertThat(passwordEncoder.matches(PASSWORD, passwordHash())).isTrue();
    }

    @Test
    void keepsSecretsOutOfTheLogsAndTheDatabaseWhenSendingFails(CapturedOutput output) throws Exception {
        var brokenEmail = FakeEmailSender.BROKEN_ADDRESS + email;
        var password = "secret " + email;

        send(ACCOUNTS, Map.of("name", "Raj", "email", brokenEmail, "password", password))
                .andExpect(status().isAccepted());

        await().until(() -> !emails.sentTo(brokenEmail).isEmpty());
        var token = tokenIn(emails.sentTo(brokenEmail).getFirst());

        var accountId = jdbc.sql("SELECT id FROM accounts WHERE email = ?")
                .param(brokenEmail)
                .query(UUID.class)
                .single();

        await().untilAsserted(() -> assertThat(eventsOf(accountId))
                .singleElement()
                .satisfies(event -> {
                    assertThat(event).containsEntry("status", "FAILED");
                    assertThat((String) event.get("serialized_event")).doesNotContain(token, email);
                }));

        assertThat(output).doesNotContain(token, email);
        assertThat(new VerifyEmailRequest(token, password).toString()).doesNotContain(token, password);
    }

    // New link

    @Test
    void sendsANewLinkAndStopsTheOldOne() throws Exception {
        signUp("Raj", PASSWORD);
        var oldToken = tokenIn(onlyEmail());
        oneMinutePasses();

        askForNewLink(" " + email.toUpperCase() + "\u00a0")
                .andExpect(status().isAccepted())
                .andExpect(content().string(""));

        var newToken = tokenIn(emailNumber(2));
        confirm(oldToken, PASSWORD).andExpect(jsonPath("$.code").value("INVALID_VERIFICATION_LINK"));
        confirm(newToken, PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void sendsAtMostOneLinkPerMinute() throws Exception {
        signUp("Raj", PASSWORD);
        var token = tokenIn(onlyEmail());

        askForNewLink(email).andExpect(status().isAccepted());
        signUp("Raj", PASSWORD);

        staysAt(1);
        confirm(token, PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void givesTheSameAnswerWhenThereIsNothingToConfirm() throws Exception {
        askForNewLink(email)
                .andExpect(status().isAccepted())
                .andExpect(content().string(""));
        staysAt(0);

        createConfirmedAccount();
        askForNewLink(email)
                .andExpect(status().isAccepted())
                .andExpect(content().string(""));
        staysAt(1);
    }

    @Test
    void sendsNoNewLinkForADeletedAccount() throws Exception {
        signUp("Raj", PASSWORD);
        onlyEmail();
        oneMinutePasses();
        deleteAccount();

        askForNewLink(email)
                .andExpect(status().isAccepted())
                .andExpect(content().string(""));

        staysAt(1);
    }

    // Confirm

    @Test
    void confirmsTheEmail() throws Exception {
        signUp("Raj", PASSWORD);

        confirm(tokenIn(onlyEmail()), PASSWORD)
                .andExpect(status().isNoContent())
                .andExpect(content().string(""))
                .andExpect(cookie().doesNotExist("__Host-session"));

        assertThat(account().get("email_verified_at")).isNotNull();
        assertThat(countVerifications()).isZero();
    }

    @Test
    void needsTheRightPasswordAndThenStillWorks() throws Exception {
        signUp("Raj", PASSWORD);
        var token = tokenIn(onlyEmail());

        confirm(token, "wrong password")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_PASSWORD"));
        assertThat(account()).containsEntry("email_verified_at", null);

        confirm(token, PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void refusesAUsedLink() throws Exception {
        signUp("Raj", PASSWORD);
        var token = tokenIn(onlyEmail());
        confirm(token, PASSWORD);

        assertLinkRefused(token);
    }

    @Test
    void refusesAnUnknownLink() throws Exception {
        assertLinkRefused("unknown");
    }

    @Test
    void refusesAnOldLink() throws Exception {
        signUp("Raj", PASSWORD);
        var token = tokenIn(onlyEmail());

        jdbc.sql("""
                        UPDATE email_verifications
                        SET created_at = created_at - interval '24 hours', expires_at = expires_at - interval '24 hours'
                        WHERE account_id = (SELECT id FROM accounts WHERE email = ?)
                        """).param(email).update();

        assertLinkRefused(token);
        assertThat(account()).containsEntry("email_verified_at", null);
    }

    @Test
    void refusesTheLinkOfADeletedAccount() throws Exception {
        signUp("Raj", PASSWORD);
        var token = tokenIn(onlyEmail());
        deleteAccount();

        assertLinkRefused(token);
    }

    @Test
    void acceptsALinkOnlyOnceForTwoRequestsAtTheSameMoment() throws Exception {
        signUp("Raj", PASSWORD);
        var token = tokenIn(onlyEmail());

        var first = CompletableFuture.supplyAsync(() -> unchecked(() -> confirm(token, PASSWORD)));
        var second = CompletableFuture.supplyAsync(() -> unchecked(() -> confirm(token, PASSWORD)));

        assertThat(Stream.of(first.get(), second.get())
                        .map(result -> result.andReturn().getResponse().getStatus()))
                .containsExactlyInAnyOrder(204, 400);
    }

    // Without a lock, the owner could confirm an account that already has a stranger's password.
    @Test
    void checksTheNewestPasswordWhenItChangesAtTheSameMoment() throws Exception {
        signUp("Raj", PASSWORD);
        var token = tokenIn(onlyEmail());
        var strangersHash = passwordEncoder.encode(OTHER_PASSWORD);
        var owner = new CompletableFuture<ResultActions>();

        transaction.executeWithoutResult(_ -> {
            jdbc.sql("UPDATE accounts SET password_hash = ? WHERE email = ?")
                    .params(strangersHash, email)
                    .update();

            owner.completeAsync(() -> unchecked(() -> confirm(token, PASSWORD)));
            await().until(this::someoneWaitsForTheDatabase);
        });

        owner.get().andExpect(jsonPath("$.code").value("WRONG_PASSWORD"));
        assertThat(account()).containsEntry("email_verified_at", null);
    }

    // Both addresses

    @ParameterizedTest
    @ValueSource(strings = {NEW_LINK, CONFIRM})
    void needsTheCsrfToken(String address) throws Exception {
        mvc.perform(MockMvcRequestBuilders.post(address)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @MethodSource
    void refusesWrongFields(String address, Map<String, String> body, String wrongField) throws Exception {
        send(address, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[*].field").value(contains(wrongField)));
    }

    static Stream<Arguments> refusesWrongFields() {
        return Stream.of(
                Arguments.of(NEW_LINK, Map.of(), "email"),
                Arguments.of(NEW_LINK, Map.of("email", "no-at-sign"), "email"),
                Arguments.of(NEW_LINK, Map.of("email", "raj@localhost"), "email"),
                Arguments.of(CONFIRM, Map.of("password", PASSWORD), "token"),
                Arguments.of(CONFIRM, Map.of("token", " ", "password", PASSWORD), "token"),
                Arguments.of(CONFIRM, Map.of("token", "a".repeat(101), "password", PASSWORD), "token"),
                Arguments.of(CONFIRM, Map.of("token", "a"), "password"),
                Arguments.of(CONFIRM, Map.of("token", "a", "password", ""), "password"),
                Arguments.of(CONFIRM, Map.of("token", "a", "password", "a".repeat(73)), "password"));
    }

    private void assertLinkRefused(String token) throws Exception {
        confirm(token, PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_VERIFICATION_LINK"))
                .andExpect(jsonPath("$.detail").value("This link is no longer valid. Ask for a new one."));
    }

    private ResultActions signUp(String name, String password) throws Exception {
        return send(ACCOUNTS, Map.of("name", name, "email", email, "password", password))
                .andExpect(status().isAccepted());
    }

    private ResultActions askForNewLink(String email) throws Exception {
        return send(NEW_LINK, Map.of("email", email));
    }

    private ResultActions confirm(String token, String password) throws Exception {
        return send(CONFIRM, Map.of("token", token, "password", password));
    }

    private ResultActions send(String address, Map<String, String> body) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post(address)
                .with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private void createConfirmedAccount() throws Exception {
        signUp("Raj", PASSWORD);
        confirm(tokenIn(onlyEmail()), PASSWORD).andExpect(status().isNoContent());
    }

    private void deleteAccount() {
        jdbc.sql("UPDATE accounts SET deleted_at = now() WHERE email = ?")
                .param(email)
                .update();
    }

    /** So long ago that the owner can no longer restore it. */
    private void deleteAccountLongAgo() {
        jdbc.sql("UPDATE accounts SET deleted_at = now() - interval '31 days' WHERE email = ?")
                .param(email)
                .update();
    }

    private void oneMinutePasses() {
        jdbc.sql("""
                        UPDATE email_verifications SET created_at = created_at - interval '1 minute'
                        WHERE account_id = (SELECT id FROM accounts WHERE email = ?)
                        """).param(email).update();
    }

    private EmailMessage onlyEmail() {
        return emailNumber(1);
    }

    private EmailMessage emailNumber(int number) {
        await().untilAsserted(() -> assertThat(emails.sentTo(email)).hasSize(number));

        return emails.sentTo(email).getLast();
    }

    /** Emails are sent in the background, so wait a little to be sure that none comes. */
    private void staysAt(int count) {
        await().during(Duration.ofMillis(500))
                .untilAsserted(() -> assertThat(emails.sentTo(email)).hasSize(count));
    }

    private static String tokenIn(EmailMessage message) {
        return message.button().address().substring(LINK_START.length());
    }

    private Map<String, Object> account() {
        return jdbc.sql("SELECT * FROM accounts WHERE email = ?")
                .param(email)
                .query()
                .singleRow();
    }

    private String passwordHash() {
        return (String) account().get("password_hash");
    }

    private Map<String, Object> verification() {
        return jdbc.sql("SELECT * FROM email_verifications WHERE account_id = ?")
                .param(account().get("id"))
                .query()
                .singleRow();
    }

    private int countVerifications() {
        return jdbc.sql("SELECT count(*) FROM email_verifications WHERE account_id = ?")
                .param(account().get("id"))
                .query(Integer.class)
                .single();
    }

    private List<Map<String, Object>> eventsOf(UUID accountId) {
        return jdbc.sql("SELECT * FROM event_publication WHERE serialized_event LIKE ?")
                .param("%" + accountId + "%")
                .query()
                .listOfRows();
    }

    private boolean someoneWaitsForTheDatabase() {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM pg_stat_activity WHERE wait_event_type = 'Lock')")
                .query(Boolean.class)
                .single();
    }

    private static <T> T unchecked(Callable<T> action) {
        try {
            return action.call();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
