package com.veryplace.account.internal.deletion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.email.EmailMessage;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

/** What a user does to delete and to restore an account, step by step. */
@TestComponent
@RequiredArgsConstructor
public class DeletionSteps {

    static final String DELETION = "/api/v1/accounts/me/deletion";
    static final String RESTORE = "/api/v1/auth/restore-account";

    private static final String LINK_START = "http://localhost:3000/restore-account#token=";

    private final MockMvc mvc;
    private final JsonMapper json;
    private final JdbcClient jdbc;
    private final FakeEmailSender emails;

    /** With the password. */
    ResultActions delete(TestUser user) throws Exception {
        return delete(user, Map.of("currentPassword", TestUsers.PASSWORD));
    }

    ResultActions delete(TestUser user, Map<String, String> proof) throws Exception {
        return send(post(DELETION).with(user), proof);
    }

    /** Returns the code from the email. */
    String deleteAndGetToken(TestUser user) throws Exception {
        delete(user).andExpect(status().isOk());

        return tokenIn(newestEmailTo(user, 1));
    }

    ResultActions restore(String token) throws Exception {
        return send(post(RESTORE), Map.of("token", token));
    }

    ResultActions logIn(TestUser user, String password) throws Exception {
        return send(post("/api/v1/auth/login"), Map.of("email", user.email(), "password", password));
    }

    ResultActions send(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return mvc.perform(request.with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    int statusOfMe(TestUser user) throws Exception {
        return mvc.perform(get("/api/v1/accounts/me").with(user))
                .andReturn()
                .getResponse()
                .getStatus();
    }

    /** Emails are sent in the background, so wait until this many have arrived. */
    EmailMessage newestEmailTo(TestUser user, int count) {
        await().untilAsserted(() -> assertThat(emails.sentTo(user.email())).hasSize(count));

        return emails.sentTo(user.email()).getLast();
    }

    /** Waits a little to be sure that no more emails come. */
    void emailsStayAt(TestUser user, int count) {
        await().during(Duration.ofMillis(500))
                .untilAsserted(() -> assertThat(emails.sentTo(user.email())).hasSize(count));
    }

    static String tokenIn(EmailMessage message) {
        assertThat(message.button().address()).startsWith(LINK_START);

        return message.button().address().substring(LINK_START.length());
    }

    boolean isDeleted(UUID accountId) {
        return jdbc.sql("SELECT deleted_at IS NOT NULL FROM accounts WHERE id = ?")
                .param(accountId)
                .query(Boolean.class)
                .single();
    }

    void removePassword(UUID accountId) {
        jdbc.sql("UPDATE accounts SET password_hash = NULL WHERE id = ?")
                .param(accountId)
                .update();
    }

    void saveUsername(UUID accountId, String username) {
        jdbc.sql("INSERT INTO usernames (username, account_id) VALUES (?, ?)")
                .params(username, accountId)
                .update();
    }

    /** Moves the deletion and its link into the past. */
    void timePasses(TestUser user, Duration time) {
        jdbc.sql("UPDATE accounts SET deleted_at = deleted_at - make_interval(secs => ?) WHERE id = ?")
                .params(time.toSeconds(), user.id())
                .update();
        jdbc.sql("""
                        UPDATE account_restores
                        SET created_at = created_at - make_interval(secs => :seconds),
                            expires_at = expires_at - make_interval(secs => :seconds)
                        WHERE account_id = :id
                        """).param("seconds", time.toSeconds()).param("id", user.id()).update();
    }

    int count(String table, UUID accountId) {
        return jdbc.sql("SELECT count(*) FROM " + table + " WHERE account_id = ?")
                .param(accountId)
                .query(Integer.class)
                .single();
    }

    /** The newest entry in the security history. */
    Optional<String> lastEntryOf(UUID accountId) {
        List<String> kinds = jdbc.sql("SELECT kind FROM security_events WHERE account_id = ? ORDER BY id")
                .param(accountId)
                .query(String.class)
                .list();

        return kinds.isEmpty() ? Optional.empty() : Optional.of(kinds.getLast());
    }
}
