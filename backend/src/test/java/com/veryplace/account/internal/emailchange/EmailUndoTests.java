package com.veryplace.account.internal.emailchange;

import static com.veryplace.account.TestUsers.PASSWORD;
import static com.veryplace.account.internal.emailchange.EmailChangeSteps.newAddress;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountBlockReason;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.account.UserActions;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Someone knew the password and changed the email. The owner of the old email takes the account back. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class, EmailChangeSteps.class})
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class EmailUndoTests {

    private static final String NEW_PASSWORD = "another good password";

    private final String newEmail = newAddress();

    @Autowired
    TestUsers users;

    @Autowired
    EmailChangeSteps steps;

    @Autowired
    EmailChangeService changes;

    @Autowired
    UserActions actions;

    @Autowired
    FakeEmailSender emails;

    @Autowired
    JdbcClient jdbc;

    TestUser user;

    @BeforeEach
    void logIn() throws Exception {
        user = users.createAndLogIn();
    }

    @Test
    void tellsTheOldAddress() throws Exception {
        steps.changeAndGetUndoToken(user, newEmail);

        var message = steps.onlyEmailTo(user.email());
        assertThat(message.subject()).isEqualTo("Your email address was changed");
        assertThat(message.button().address())
                .matches("http://localhost:3000/undo-email-change#token=[A-Za-z0-9_-]{43}");
        // Later someone else may read this inbox, for example at an old job.
        assertThat(message.paragraphs()).noneMatch(text -> text.contains(newEmail));
    }

    @Test
    void givesTheAccountBack() throws Exception {
        var token = steps.changeAndGetUndoToken(user, newEmail);

        steps.undo(token, NEW_PASSWORD).andExpect(status().isNoContent());

        assertThat(steps.savedEmailOf(user.id())).isEqualTo(user.email());
        assertThat(steps.statusOfMe(user)).isEqualTo(401);
        steps.logIn(user.email(), NEW_PASSWORD).andExpect(status().isNoContent());
        steps.logIn(user.email(), PASSWORD).andExpect(jsonPath("$.code").value("WRONG_LOGIN"));
        steps.logIn(newEmail, NEW_PASSWORD).andExpect(jsonPath("$.code").value("WRONG_LOGIN"));
    }

    // With a login through Google, the other person could come back without the password.
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void bringsBackTheGoogleLoginFromBefore(boolean hadGoogle) throws Exception {
        var googleId = hadGoogle ? "google of the owner " + user.id() : null;
        setGoogleId(googleId);
        var token = steps.changeAndGetUndoToken(user, newEmail);
        setGoogleId("google of a stranger " + user.id());

        steps.undo(token, NEW_PASSWORD).andExpect(status().isNoContent());

        assertThat(jdbc.sql("SELECT google_id FROM accounts WHERE id = ?")
                        .param(user.id())
                        .query(String.class)
                        .optional())
                .isEqualTo(Optional.ofNullable(googleId));
    }

    // The email about the deletion went to the address of the other person, so this link must be enough.
    @Test
    void alsoRestoresAnAccountThatTheOtherPersonDeleted() throws Exception {
        var token = steps.changeAndGetUndoToken(user, newEmail);
        steps.send(post("/api/v1/accounts/me/deletion").with(user), Map.of("currentPassword", PASSWORD))
                .andExpect(status().isOk());
        await().untilAsserted(() -> assertThat(emails.sentTo(newEmail)).hasSize(2));
        var linkOfTheOtherPerson =
                EmailChangeSteps.tokenIn(emails.sentTo(newEmail).getLast());

        steps.undo(token, NEW_PASSWORD).andExpect(status().isNoContent());

        steps.logIn(user.email(), NEW_PASSWORD).andExpect(status().isNoContent());
        steps.send(post("/api/v1/auth/restore-account"), Map.of("token", linkOfTheOtherPerson))
                .andExpect(jsonPath("$.code").value("INVALID_RESTORE_LINK"));
        assertThat(jdbc.sql("SELECT kind FROM security_events WHERE account_id = ? ORDER BY id")
                        .param(user.id())
                        .query(String.class)
                        .list())
                .containsSubsequence("ACCOUNT_DELETED", "EMAIL_CHANGE_UNDONE", "ACCOUNT_RESTORED");
    }

    /** The other person sent spam, so we blocked the account. The owner can prove who they are only after the undo. */
    @Test
    void theOwnerOfABlockedAccountGetsTheEmailBackButNotTheAccess() throws Exception {
        var token = steps.changeAndGetUndoToken(user, newEmail);
        actions.block(user.id(), AccountBlockReason.SPAM);
        actions.delete(user.id());

        steps.undo(token, NEW_PASSWORD).andExpect(status().isNoContent());

        assertThat(steps.savedEmailOf(user.id())).isEqualTo(user.email());
        steps.logIn(user.email(), NEW_PASSWORD).andExpect(jsonPath("$.code").value("ACCOUNT_BLOCKED"));
        assertThat(jdbc.sql("SELECT deleted_at IS NOT NULL FROM accounts WHERE id = ?")
                        .param(user.id())
                        .query(Boolean.class)
                        .single())
                .isTrue();
    }

    @Test
    void theOwnerCanChangeTheEmailAgainAtOnce() throws Exception {
        steps.undo(steps.changeAndGetUndoToken(user, newEmail), NEW_PASSWORD).andExpect(status().isNoContent());

        var session = steps.logIn(user.email(), NEW_PASSWORD)
                .andReturn()
                .getResponse()
                .getCookie("__Host-session");
        var again = new TestUser(user.id(), user.email(), session);

        steps.show(again).andExpect(jsonPath("$.nextChangeAt").isEmpty());
        steps.ask(again, newAddress(), NEW_PASSWORD).andExpect(status().isAccepted());
    }

    // The legal owner of the account may have changed the email, and someone else reads the old inbox.
    @Test
    void tellsTheAddressThatWasRemoved() throws Exception {
        var token = steps.changeAndGetUndoToken(user, newEmail);

        steps.undo(token, NEW_PASSWORD).andExpect(status().isNoContent());

        await().untilAsserted(() -> assertThat(emails.sentTo(newEmail)).hasSize(2));
        var message = emails.sentTo(newEmail).getLast();
        assertThat(message.subject()).isEqualTo("Your email change was undone");
        assertThat(message.button().address()).endsWith("/forgot-password");
        assertThat(message.paragraphs()).noneMatch(text -> text.contains(user.email()));
    }

    // Otherwise a thief could change the email twice, and the link for the owner would be gone.
    @Test
    void theEmailCanChangeOnlyOnceInSevenDays() throws Exception {
        steps.changeAndGetUndoToken(user, newEmail);

        steps.ask(user, newAddress(), PASSWORD)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_CHANGED_RECENTLY"));

        sevenDaysPass();
        steps.show(user).andExpect(jsonPath("$.nextChangeAt").isEmpty());
        steps.ask(user, newAddress(), PASSWORD).andExpect(status().isAccepted());
    }

    // Refused

    @Test
    void theLinkWorksOnce() throws Exception {
        var token = steps.changeAndGetUndoToken(user, newEmail);
        steps.undo(token, NEW_PASSWORD).andExpect(status().isNoContent());

        steps.undo(token, "one more password").andExpect(jsonPath("$.code").value("INVALID_UNDO_LINK"));
    }

    @Test
    void theLinkStopsAfterSevenDays() throws Exception {
        var token = steps.changeAndGetUndoToken(user, newEmail);
        sevenDaysPass();

        steps.undo(token, NEW_PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_UNDO_LINK"));

        assertThat(steps.savedEmailOf(user.id())).isEqualTo(newEmail);
    }

    @Test
    void aBadNewPasswordDoesNotUseUpTheLink() throws Exception {
        var token = steps.changeAndGetUndoToken(user, newEmail);

        steps.undo(token, AccountTestConfiguration.LEAKED_PASSWORD)
                .andExpect(jsonPath("$.code").value("LEAKED_PASSWORD"));
        steps.undo(token, "short").andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        steps.undo(token, NEW_PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void deletesTheOldAddressWhenTheLinkHasEnded() throws Exception {
        steps.changeAndGetUndoToken(user, newEmail);
        changes.deleteExpired();
        assertThat(countOfUndos()).isOne();

        sevenDaysPass();
        changes.deleteExpired();

        assertThat(countOfUndos()).isZero();
    }

    // The old address is free after a change, so its owner may have made a new account.
    @Test
    void theOldAddressMayBelongToANewAccount() throws Exception {
        var token = steps.changeAndGetUndoToken(user, newEmail);
        jdbc.sql("INSERT INTO accounts (email, name, email_verified_at) VALUES (?, 'Someone', now())")
                .param(user.email())
                .update();

        steps.undo(token, NEW_PASSWORD)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_USED"));

        assertThat(steps.savedEmailOf(user.id())).isEqualTo(newEmail);
        assertThat(steps.statusOfMe(user)).isEqualTo(200);
    }

    @Test
    void anUnconfirmedSignUpDoesNotBlockTheOwner() throws Exception {
        var token = steps.changeAndGetUndoToken(user, newEmail);
        jdbc.sql("INSERT INTO accounts (email, name, password_hash) VALUES (?, 'Someone', 'a hash')")
                .param(user.email())
                .update();

        steps.undo(token, NEW_PASSWORD).andExpect(status().isNoContent());

        assertThat(steps.savedEmailOf(user.id())).isEqualTo(user.email());
    }

    @Test
    void keepsThePasswordAndTheCodeOutOfTheLogs(CapturedOutput output) throws Exception {
        var token = steps.changeAndGetUndoToken(user, newEmail);
        steps.undo(token, "tiny1");
        steps.undo(token, NEW_PASSWORD);

        assertThat(output).doesNotContain("tiny1", NEW_PASSWORD, token, newEmail);
    }

    // Helpers

    private void setGoogleId(String googleId) {
        jdbc.sql("UPDATE accounts SET google_id = ? WHERE id = ?")
                .params(googleId, user.id())
                .update();
    }

    private int countOfUndos() {
        return jdbc.sql("SELECT count(*) FROM email_undos WHERE account_id = ?")
                .param(user.id())
                .query(Integer.class)
                .single();
    }

    private void sevenDaysPass() {
        jdbc.sql("""
                        UPDATE email_undos
                        SET created_at = created_at - interval '7 days', expires_at = expires_at - interval '7 days'
                        WHERE account_id = ?
                        """).param(user.id()).update();
    }
}
