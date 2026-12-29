package com.veryplace.account.internal.passwordreset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.common.FailedEvents;
import com.veryplace.common.LoginSessions;
import com.veryplace.email.EmailMessage;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class})
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class PasswordResetControllerTests {

    private static final String FORGOT = "/api/v1/auth/forgot-password";
    private static final String RESET = "/api/v1/auth/reset-password";
    private static final String LOG_IN = "/api/v1/auth/login";

    private static final String LINK_START = "http://localhost:3000/reset-password#token=";
    private static final String OLD_PASSWORD = "correct horse battery";
    private static final String NEW_PASSWORD = "another good password";

    // A new email for each test, because these tests really save their accounts.
    private final String email = UUID.randomUUID() + "@example.com";
    private UUID accountId;

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TransactionTemplate transaction;

    @Autowired
    JsonMapper json;

    @Autowired
    FakeEmailSender emails;

    @Autowired
    FailedEvents failedEvents;

    @MockitoSpyBean
    PasswordEncoder passwordEncoder;

    @MockitoSpyBean
    LoginSessions sessions;

    @BeforeEach
    void createAccount() {
        accountId = jdbc.sql("""
                        INSERT INTO accounts (email, name, password_hash, email_verified_at)
                        VALUES (?, 'Raj', ?, now()) RETURNING id
                        """)
                .params(email, passwordEncoder.encode(OLD_PASSWORD))
                .query(UUID.class)
                .single();
    }

    // Ask for a link

    @Test
    void sendsALink() throws Exception {
        askForLink(" " + email.toUpperCase() + "\u00a0")
                .andExpect(status().isAccepted())
                .andExpect(content().string(""));

        var message = emailNumber(1);
        assertThat(message.subject()).isEqualTo("Choose a new VeryPlace password");
        assertThat(message.button().address()).matches(LINK_START + "[A-Za-z0-9_-]{43}");
        assertThat(message.paragraphs()).noneMatch(text -> text.contains("Raj"));

        // Asking changes nothing yet.
        logIn(OLD_PASSWORD).andExpect(status().isNoContent());
    }

    /** The first try has already created a link, and we never create two of them in one minute. */
    @Test
    void anEmailThatCouldNotGoOutGetsANewLinkLater() throws Exception {
        String brokenEmail = FakeEmailSender.BROKEN_ADDRESS + email;
        jdbc.sql("UPDATE accounts SET email = ? WHERE id = ?")
                .params(brokenEmail, accountId)
                .update();

        askForLink(brokenEmail);
        await().untilAsserted(() -> assertThat(failedEvents()).isEqualTo(1));

        tryFailedEventsAgain();
        await().during(Duration.ofMillis(500))
                .untilAsserted(() -> assertThat(failedEvents()).isEqualTo(1));
        assertThat(emails.sentTo(brokenEmail)).hasSize(1);

        timePasses("3 minutes");
        jdbc.sql("UPDATE event_publication SET publication_date = publication_date - INTERVAL '3 minutes'")
                .update();
        tryFailedEventsAgain();

        await().untilAsserted(() -> assertThat(emails.sentTo(brokenEmail)).hasSize(2));
        assertThat(emails.sentTo(brokenEmail))
                .extracting(message -> message.button().address())
                .doesNotHaveDuplicates();
    }

    @Test
    void savesOnlyAHashOfTheCodeForOneHour() throws Exception {
        var token = newToken();
        var hash = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));

        var saved = jdbc.sql("""
                        SELECT token_hash, expires_at - created_at = interval '1 hour' AS one_hour
                        FROM password_resets WHERE account_id = ?
                        """).param(accountId).query().singleRow();

        assertThat(saved).containsEntry("token_hash", hash).containsEntry("one_hour", true);
    }

    @Test
    void saysClearlyWhenThereIsNoAccount() throws Exception {
        var unknown = "unknown-" + email;

        askForLink(unknown)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NO_ACCOUNT"))
                .andExpect(jsonPath("$.detail").value("There is no VeryPlace account with this email."));

        // An email to the owner of the other account shows that we would have seen one to the unknown address.
        askForLink(email).andExpect(status().isAccepted());
        emailNumber(1);
        assertThat(emails.sentTo(unknown)).isEmpty();
    }

    /** Someone who types the wrong address must never get into the account of another person. */
    @Test
    void theLinkOpensOnlyTheAccountWithThisEmail() throws Exception {
        String other = UUID.randomUUID() + "@example.com";
        jdbc.sql("""
                        INSERT INTO accounts (email, name, password_hash, email_verified_at)
                        VALUES (?, 'Asha', ?, now())
                        """).params(other, passwordEncoder.encode(OLD_PASSWORD)).update();

        resetPassword(newToken(), NEW_PASSWORD).andExpect(status().isNoContent());

        logIn(NEW_PASSWORD).andExpect(status().isNoContent());
        send(LOG_IN, Map.of("email", other, "password", OLD_PASSWORD)).andExpect(status().isNoContent());
    }

    @Test
    void sendsAtMostOneLinkPerMinute() throws Exception {
        var token = newToken();

        askForLink(email).andExpect(status().isAccepted());

        emailsStayAt(1);
        resetPassword(token, NEW_PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void stopsTheOldLinkWhenItSendsANewOne() throws Exception {
        var oldToken = newToken();
        timePasses("1 minute");

        askForLink(email);
        var newToken = tokenIn(emailNumber(2));

        assertLinkRefused(oldToken);
        resetPassword(newToken, NEW_PASSWORD).andExpect(status().isNoContent());
    }

    // Choose a new password

    @Test
    void savesTheNewPassword() throws Exception {
        resetPassword(newToken(), NEW_PASSWORD)
                .andExpect(status().isNoContent())
                .andExpect(content().string(""))
                // The user logs in with the new password next.
                .andExpect(cookie().doesNotExist("__Host-session"));

        logIn(OLD_PASSWORD).andExpect(jsonPath("$.code").value("WRONG_LOGIN"));
        logIn(NEW_PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void logsTheUserOutEverywhere() throws Exception {
        logIn(OLD_PASSWORD);
        logIn(OLD_PASSWORD);
        assertThat(countSessions(accountId)).isEqualTo(2);

        var otherUser = UUID.randomUUID();
        insertSession(otherUser);

        resetPassword(newToken(), NEW_PASSWORD).andExpect(status().isNoContent());

        assertThat(countSessions(accountId)).isZero();
        assertThat(countSessions(otherUser)).isEqualTo(1);
    }

    @Test
    void changesNothingWhenItCannotLogTheUserOut() throws Exception {
        var token = newToken();
        doThrow(new IllegalStateException("Expected by the test"))
                .when(sessions)
                .endAll(any());

        resetPassword(token, NEW_PASSWORD).andExpect(status().isInternalServerError());

        logIn(OLD_PASSWORD).andExpect(status().isNoContent());
        emailsStayAt(1);

        reset(sessions);
        resetPassword(token, NEW_PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void tellsTheOwnerAboutTheNewPassword() throws Exception {
        resetPassword(newToken(), NEW_PASSWORD);

        var message = emailNumber(2);
        assertThat(message.subject()).isEqualTo("Your password was changed");
        assertThat(message.button().address()).isEqualTo("http://localhost:3000/login");
    }

    // The link proves that the user owns the email. A password that a stranger chose at sign-up is gone.
    @Test
    void confirmsTheEmailToo() throws Exception {
        change("email_verified_at = NULL");
        jdbc.sql("""
                        INSERT INTO email_verifications (account_id, token_hash, created_at, expires_at)
                        VALUES (?, sha256(?), now(), now() + interval '1 day')
                        """).params(accountId, email.getBytes(StandardCharsets.UTF_8)).update();

        resetPassword(newToken(), NEW_PASSWORD).andExpect(status().isNoContent());

        logIn(NEW_PASSWORD).andExpect(status().isNoContent());
        assertThat(count("email_verifications", accountId)).isZero();
    }

    @Test
    void keepsTheDateOfAnEarlierConfirmation() throws Exception {
        change("email_verified_at = '2026-01-01T00:00:00Z'");

        resetPassword(newToken(), NEW_PASSWORD).andExpect(status().isNoContent());

        assertThat(jdbc.sql("SELECT email_verified_at = '2026-01-01T00:00:00Z' FROM accounts WHERE id = ?")
                        .param(accountId)
                        .query(Boolean.class)
                        .single())
                .isTrue();
    }

    @Test
    void givesAGoogleOnlyAccountItsFirstPassword() throws Exception {
        change("password_hash = NULL");

        resetPassword(newToken(), NEW_PASSWORD).andExpect(status().isNoContent());

        logIn(NEW_PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void keepsTheLinkWhenThePasswordIsRefused() throws Exception {
        var token = newToken();

        resetPassword(token, AccountTestConfiguration.LEAKED_PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("LEAKED_PASSWORD"));
        resetPassword(token, "short").andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        logIn(OLD_PASSWORD).andExpect(status().isNoContent());
        resetPassword(token, NEW_PASSWORD).andExpect(status().isNoContent());
    }

    // Links that must not work

    @Test
    void refusesAUsedLink() throws Exception {
        var token = newToken();
        resetPassword(token, NEW_PASSWORD).andExpect(status().isNoContent());

        assertLinkRefused(token);
        logIn(NEW_PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void refusesAnOldLink() throws Exception {
        var token = newToken();
        timePasses("1 hour");

        assertLinkRefused(token);
        logIn(OLD_PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void refusesAnUnknownLinkBeforeTheSlowWork() throws Exception {
        clearInvocations(passwordEncoder);

        assertLinkRefused("unknown");

        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void refusesTheLinkOfADeletedAccount() throws Exception {
        var token = newToken();
        change("deleted_at = now()");

        assertLinkRefused(token);
    }

    // The two kinds of links look the same, but each may do only its own work.
    @Test
    void refusesALinkThatConfirmsAnEmail() throws Exception {
        change("email_verified_at = NULL");
        send("/api/v1/auth/resend-verification", Map.of("email", email));
        var link = emailNumber(1).button().address();

        assertLinkRefused(link.substring(link.indexOf('=') + 1));
    }

    // Both requests see a good link at first. The second one must look again when it gets the lock.
    @Test
    void acceptsALinkOnlyOnceForTwoRequestsAtTheSameMoment() throws Exception {
        var token = newToken();
        var second = new CompletableFuture<ResultActions>();

        transaction.executeWithoutResult(_ -> {
            jdbc.sql("SELECT id FROM accounts WHERE id = ? FOR UPDATE")
                    .param(accountId)
                    .query(UUID.class)
                    .single();

            second.completeAsync(() -> unchecked(() -> resetPassword(token, NEW_PASSWORD)));
            await().until(this::someoneWaitsForTheDatabase);

            jdbc.sql("DELETE FROM password_resets WHERE account_id = ?")
                    .param(accountId)
                    .update();
        });

        second.get().andExpect(jsonPath("$.code").value("INVALID_RESET_LINK"));
        logIn(OLD_PASSWORD).andExpect(status().isNoContent());
    }

    // Both addresses

    @Test
    void keepsSecretsOutOfTheLogsAndTheDatabase(CapturedOutput output) throws Exception {
        var password = "secret " + email;
        var token = newToken();
        resetPassword(token, password).andExpect(status().isNoContent());
        emailNumber(2);

        assertThat(output).doesNotContain(token, password, email);
        assertThat(new ResetPasswordRequest(token, password).toString()).doesNotContain(token, password);
        assertThat(jdbc.sql("SELECT serialized_event FROM event_publication WHERE serialized_event LIKE ?")
                        .param("%" + accountId + "%")
                        .query(String.class)
                        .list())
                .noneMatch(event -> event.contains(token) || event.contains(email));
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
                Arguments.of(FORGOT, Map.of(), "email"),
                Arguments.of(FORGOT, Map.of("email", "no-at-sign"), "email"),
                Arguments.of(RESET, Map.of("newPassword", NEW_PASSWORD), "token"),
                Arguments.of(RESET, Map.of("token", "a".repeat(101), "newPassword", NEW_PASSWORD), "token"),
                Arguments.of(RESET, Map.of("token", "a"), "newPassword"),
                Arguments.of(RESET, Map.of("token", "a", "newPassword", "12345"), "newPassword"),
                Arguments.of(RESET, Map.of("token", "a", "newPassword", "a".repeat(73)), "newPassword"));
    }

    private void assertLinkRefused(String token) throws Exception {
        resetPassword(token, "a third password")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RESET_LINK"))
                .andExpect(jsonPath("$.detail").value("This link is no longer valid. Ask for a new one."));
    }

    /** Asks for the first link of this account and reads it from the email. */
    private String newToken() throws Exception {
        askForLink(email).andExpect(status().isAccepted());

        return tokenIn(emailNumber(1));
    }

    private ResultActions askForLink(String email) throws Exception {
        return send(FORGOT, Map.of("email", email));
    }

    private ResultActions resetPassword(String token, String newPassword) throws Exception {
        return send(RESET, Map.of("token", token, "newPassword", newPassword));
    }

    private ResultActions logIn(String password) throws Exception {
        return send(LOG_IN, Map.of("email", email, "password", password));
    }

    private ResultActions send(String address, Map<String, String> body) throws Exception {
        return mvc.perform(post(address)
                .with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private void change(String columns) {
        jdbc.sql("UPDATE accounts SET " + columns + " WHERE id = ?")
                .param(accountId)
                .update();
    }

    private void timePasses(String time) {
        jdbc.sql("""
                        UPDATE password_resets
                        SET created_at = created_at - CAST(? AS interval), expires_at = expires_at - CAST(? AS interval)
                        WHERE account_id = ?
                        """).params(time, time, accountId).update();
    }

    private int failedEvents() {
        return jdbc.sql("""
                        SELECT count(*) FROM event_publication
                        WHERE status = 'FAILED' AND serialized_event LIKE '%' || ? || '%'
                        """).param(accountId.toString()).query(Integer.class).single();
    }

    private void tryFailedEventsAgain() {
        failedEvents.tryAllAgain();
    }

    private EmailMessage emailNumber(int number) {
        await().untilAsserted(() -> assertThat(emails.sentTo(email)).hasSize(number));

        return emails.sentTo(email).getLast();
    }

    /** Emails are sent in the background, so wait a little to be sure that no more come. */
    private void emailsStayAt(int count) {
        await().during(Duration.ofMillis(500))
                .untilAsserted(() -> assertThat(emails.sentTo(email)).hasSize(count));
    }

    private static String tokenIn(EmailMessage message) {
        return message.button().address().substring(LINK_START.length());
    }

    private void insertSession(UUID accountId) {
        var id = UUID.randomUUID().toString();
        jdbc.sql("INSERT INTO spring_session VALUES (?, ?, 0, 0, 86400, ?, ?)")
                .params(id, id, Long.MAX_VALUE, accountId.toString())
                .update();
    }

    private int countSessions(UUID accountId) {
        return jdbc.sql("SELECT count(*) FROM spring_session WHERE principal_name = ?")
                .param(accountId.toString())
                .query(Integer.class)
                .single();
    }

    private int count(String table, UUID accountId) {
        return jdbc.sql("SELECT count(*) FROM " + table + " WHERE account_id = ?")
                .param(accountId)
                .query(Integer.class)
                .single();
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
