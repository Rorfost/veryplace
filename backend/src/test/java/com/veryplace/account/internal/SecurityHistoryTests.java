package com.veryplace.account.internal;

import static com.veryplace.account.TestUsers.PASSWORD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.account.internal.shared.SecurityHistory;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

/** What each feature of the account saves in the history. The logins with Google are in GoogleLoginTests. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class SecurityHistoryTests {

    private static final String CHROME_ON_WINDOWS =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Safari/537.36";
    private static final String NEW_PASSWORD = "another good password";

    @Autowired
    MockMvc mvc;

    @Autowired
    JsonMapper json;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TestUsers users;

    @Autowired
    FakeEmailSender emails;

    @Autowired
    SecurityHistory history;

    TestUser user;

    @BeforeEach
    void logIn() throws Exception {
        user = users.createAndLogIn(CHROME_ON_WINDOWS);
    }

    @Test
    void savesALoginWithItsDevice() {
        var saved = jdbc.sql(
                        "SELECT *, created_at > now() - interval '1 minute' AS is_new FROM security_events WHERE account_id = ?")
                .param(user.id())
                .query()
                .singleRow();

        assertThat(saved)
                .containsEntry("kind", "LOGGED_IN_WITH_PASSWORD")
                .containsEntry("browser", "Chrome")
                .containsEntry("system", "Windows")
                .containsEntry("is_new", true);
    }

    @Test
    void savesNothingPrivate() {
        var columns = jdbc.sql("SELECT * FROM security_events WHERE account_id = ?")
                .param(user.id())
                .query()
                .singleRow();

        // Think about the privacy of the users before you add a column here.
        assertThat(columns).containsOnlyKeys("id", "account_id", "kind", "browser", "system", "created_at");
    }

    // A stranger could fill the history of someone else.
    @Test
    void savesNoWrongLogin() throws Exception {
        send(post("/api/v1/auth/login"), Map.of("email", user.email(), "password", "wrong"))
                .andExpect(status().isBadRequest());

        assertThat(newEntries()).isEmpty();
    }

    @Test
    void savesALogoutOnce() throws Exception {
        mvc.perform(post("/api/v1/auth/logout").with(user)).andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/auth/logout").with(user)).andExpect(status().isNoContent());

        assertThat(newEntries()).containsExactly("LOGGED_OUT");
    }

    @Test
    void savesWhenTheUserLogsOutOneDevice() throws Exception {
        var phone = users.logInAgain(user, "A phone");
        var phoneId = JsonPath.<String>read(
                mvc.perform(get("/api/v1/sessions").with(phone))
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$[0].id");

        mvc.perform(delete("/api/v1/sessions/" + phoneId).with(user)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/sessions/" + phoneId).with(user)).andExpect(status().isNotFound());

        assertThat(newEntries()).containsExactly("LOGGED_IN_WITH_PASSWORD", "DEVICE_LOGGED_OUT");
    }

    @Test
    void savesWhenTheUserLogsOutAllOtherDevices() throws Exception {
        users.logInAgain(user, "A phone");

        mvc.perform(delete("/api/v1/sessions/others").with(user)).andExpect(status().isNoContent());
        // Now there is no other device, so nothing happens.
        mvc.perform(delete("/api/v1/sessions/others").with(user)).andExpect(status().isNoContent());

        assertThat(newEntries()).containsExactly("LOGGED_IN_WITH_PASSWORD", "OTHER_DEVICES_LOGGED_OUT");
    }

    @Test
    void savesANewPassword() throws Exception {
        changePassword("wrong", NEW_PASSWORD).andExpect(status().isBadRequest());
        assertThat(newEntries()).isEmpty();

        changePassword(PASSWORD, NEW_PASSWORD).andExpect(status().isNoContent());
        assertThat(newEntries()).containsExactly("PASSWORD_CHANGED");
    }

    @Test
    void savesAPasswordReset() throws Exception {
        send(post("/api/v1/auth/forgot-password"), Map.of("email", user.email()));
        var token = tokenSentTo(user.email());

        // Anyone can ask for a link, so only the new password counts.
        assertThat(newEntries()).isEmpty();

        send(post("/api/v1/auth/reset-password"), Map.of("token", token, "newPassword", NEW_PASSWORD))
                .andExpect(status().isNoContent());

        assertThat(newEntries()).containsExactly("PASSWORD_RESET");
    }

    @Test
    void savesEveryStepOfANewEmail() throws Exception {
        var newEmail = UUID.randomUUID() + "@example.com";

        send(
                        post("/api/v1/accounts/me/email-change").with(user),
                        Map.of("newEmail", newEmail, "currentPassword", PASSWORD))
                .andExpect(status().isAccepted());
        assertThat(newEntries()).containsExactly("EMAIL_CHANGE_REQUESTED");

        send(post("/api/v1/auth/confirm-email-change").with(user), Map.of("token", tokenSentTo(newEmail)))
                .andExpect(status().isNoContent());
        assertThat(newEntries()).containsExactly("EMAIL_CHANGE_REQUESTED", "EMAIL_CHANGED");

        send(
                        post("/api/v1/auth/undo-email-change"),
                        Map.of("token", tokenSentTo(user.email()), "newPassword", NEW_PASSWORD))
                .andExpect(status().isNoContent());
        assertThat(newEntries()).containsExactly("EMAIL_CHANGE_REQUESTED", "EMAIL_CHANGED", "EMAIL_CHANGE_UNDONE");
    }

    @Test
    void savesANewUsernameButNotTheFirstOne() throws Exception {
        var first = "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);

        chooseUsername(first);
        chooseUsername(first);
        assertThat(newEntries()).isEmpty();

        chooseUsername(first + "_new");
        assertThat(newEntries()).containsExactly("USERNAME_CHANGED");
    }

    @Test
    void changesNothingWhenTheEntryCannotBeSaved() throws Exception {
        jdbc.sql("ALTER TABLE security_events ADD CONSTRAINT broken CHECK (account_id <> '%s') NOT VALID"
                        .formatted(user.id()))
                .update();

        try {
            changePassword(PASSWORD, NEW_PASSWORD).andExpect(status().isInternalServerError());
        } finally {
            jdbc.sql("ALTER TABLE security_events DROP CONSTRAINT broken").update();
        }

        mvc.perform(get("/api/v1/accounts/me").with(user)).andExpect(status().isOk());
        send(post("/api/v1/auth/login"), Map.of("email", user.email(), "password", PASSWORD))
                .andExpect(status().isNoContent());
    }

    @Test
    void deletesEntriesAfterNinetyDays() {
        insert("LOGGED_OUT", 89);
        insert("PASSWORD_CHANGED", 91);

        history.deleteOld();

        assertThat(entries()).containsExactlyInAnyOrder("LOGGED_IN_WITH_PASSWORD", "LOGGED_OUT");
    }

    @Test
    void goesAwayWithTheAccount() {
        jdbc.sql("DELETE FROM accounts WHERE id = ?").param(user.id()).update();

        assertThat(entries()).isEmpty();
    }

    @Test
    void refusesABrokenKindAndAnUnknownAccount() {
        assertThatThrownBy(() -> insert("logged out", 0)).isInstanceOf(DataIntegrityViolationException.class);

        user = new TestUser(UUID.randomUUID(), "nobody@example.com", user.session());
        assertThatThrownBy(() -> insert("LOGGED_OUT", 0)).isInstanceOf(DataIntegrityViolationException.class);
    }

    // Helpers

    /** Oldest first. */
    private List<String> entries() {
        return jdbc.sql("SELECT kind FROM security_events WHERE account_id = ? ORDER BY id")
                .param(user.id())
                .query(String.class)
                .list();
    }

    /** Without the first login of the user. */
    private List<String> newEntries() {
        return entries().stream().skip(1).toList();
    }

    private void insert(String kind, int daysAgo) {
        jdbc.sql("""
                        INSERT INTO security_events (id, account_id, kind, created_at)
                        VALUES (uuidv7(), ?, ?, now() - make_interval(days => ?))
                        """).params(user.id(), kind, daysAgo).update();
    }

    private ResultActions changePassword(String currentPassword, String newPassword) throws Exception {
        return send(
                patch("/api/v1/accounts/me/password").with(user),
                Map.of("currentPassword", currentPassword, "newPassword", newPassword));
    }

    private void chooseUsername(String username) throws Exception {
        send(patch("/api/v1/accounts/me/username").with(user), Map.of("username", username))
                .andExpect(status().isOk());
    }

    private ResultActions send(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return mvc.perform(request.with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private String tokenSentTo(String address) {
        await().untilAsserted(() -> assertThat(emails.sentTo(address)).isNotEmpty());
        var link = emails.sentTo(address).getLast().button().address();

        return link.substring(link.indexOf('=') + 1);
    }
}
