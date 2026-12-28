package com.veryplace.account.internal.emailchange;

import static com.veryplace.account.TestUsers.PASSWORD;
import static com.veryplace.account.internal.emailchange.EmailChangeSteps.newAddress;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class, EmailChangeSteps.class})
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class EmailChangeControllerTests {

    private final String newEmail = newAddress();

    @Autowired
    TestUsers users;

    @Autowired
    EmailChangeSteps steps;

    @Autowired
    FakeEmailSender emails;

    @Autowired
    JdbcClient jdbc;

    @MockitoSpyBean
    PasswordEncoder passwordEncoder;

    TestUser user;

    @BeforeEach
    void logIn() throws Exception {
        user = users.createAndLogIn();
    }

    // Ask for the change

    @Test
    void sendsALinkAndKeepsTheOldEmailUntilThen() throws Exception {
        steps.ask(user, " " + newEmail.toUpperCase() + "\u00a0", PASSWORD)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.newEmail").value(newEmail))
                .andExpect(jsonPath("$.nextChangeAt").isEmpty());

        var message = steps.onlyEmailTo(newEmail);
        assertThat(message.subject()).isEqualTo("Confirm your new email");
        assertThat(message.button().address())
                .matches("http://localhost:3000/confirm-new-email#token=[A-Za-z0-9_-]{43}");
        // A stranger may get this email after a typing mistake.
        assertThat(message.paragraphs()).noneMatch(text -> text.contains(user.email()));

        steps.show(user).andExpect(jsonPath("$.newEmail").value(newEmail));
        assertThat(steps.savedEmailOf(user.id())).isEqualTo(user.email());
        steps.logIn(user.email(), PASSWORD).andExpect(status().isNoContent());
        steps.logIn(newEmail, PASSWORD).andExpect(jsonPath("$.code").value("WRONG_LOGIN"));
    }

    @Test
    void showsNothingBeforeTheFirstChange() throws Exception {
        steps.show(user)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newEmail").isEmpty())
                .andExpect(jsonPath("$.nextChangeAt").isEmpty());
    }

    @Test
    void needsTheCurrentPassword() throws Exception {
        steps.ask(user, newEmail, "wrong password")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_CURRENT_PASSWORD"));

        steps.show(user).andExpect(jsonPath("$.newEmail").isEmpty());
    }

    @Test
    void aUserWithoutAPasswordChoosesOneFirst() throws Exception {
        jdbc.sql("UPDATE accounts SET password_hash = NULL WHERE id = ?")
                .param(user.id())
                .update();

        steps.ask(user, newEmail, PASSWORD)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NO_PASSWORD"));
    }

    @Test
    void refusesTheEmailThatTheAccountAlreadyHas() throws Exception {
        steps.ask(user, user.email().toUpperCase(), PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SAME_EMAIL"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "no-at-sign", "raj@localhost"})
    void refusesAnEmailThatIsNotValid(String wrongEmail) throws Exception {
        steps.ask(user, wrongEmail, PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'newEmail')]").exists());
    }

    @Test
    void aNewChangeReplacesTheOneBefore() throws Exception {
        var firstToken = steps.askAndGetToken(user, newEmail);
        var secondEmail = newAddress();
        var secondToken = steps.askAndGetToken(user, secondEmail);

        steps.confirm(user, firstToken).andExpect(jsonPath("$.code").value("INVALID_EMAIL_CHANGE_LINK"));
        steps.confirm(user, secondToken).andExpect(status().isNoContent());

        assertThat(steps.savedEmailOf(user.id())).isEqualTo(secondEmail);
    }

    @Test
    void theUserCanCancel() throws Exception {
        var token = steps.askAndGetToken(user, newEmail);

        steps.cancel(user).andExpect(status().isNoContent());
        // A second click changes nothing.
        steps.cancel(user).andExpect(status().isNoContent());

        steps.show(user).andExpect(jsonPath("$.newEmail").isEmpty());
        steps.confirm(user, token).andExpect(jsonPath("$.code").value("INVALID_EMAIL_CHANGE_LINK"));
    }

    // Limits

    @Test
    void passwordTriesHereAndInThePasswordChangeCountTogether() throws Exception {
        for (int i = 0; i < 5; i++) {
            steps.ask(user, newEmail, "wrong " + i).andExpect(status().isBadRequest());
            changePassword("wrong " + i).andExpect(status().isBadRequest());
        }
        clearInvocations(passwordEncoder);

        steps.ask(user, newEmail, PASSWORD).andExpect(status().isTooManyRequests());
        changePassword(PASSWORD).andExpect(status().isTooManyRequests());

        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void sendsOneLinkPerMinuteToTheSameAddress() throws Exception {
        steps.askAndGetToken(user, newEmail);

        steps.ask(user, newEmail, PASSWORD).andExpect(status().isTooManyRequests());

        // Someone who made a typing mistake does not have to wait.
        steps.ask(user, newAddress(), PASSWORD).andExpect(status().isAccepted());
    }

    // An address that is already used

    @Test
    void onlyTheOwnerOfAUsedAddressLearnsAboutIt() throws Exception {
        var owner = users.createAndLogIn();

        steps.ask(user, owner.email(), PASSWORD)
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.newEmail").value(owner.email()));
        steps.show(user).andExpect(jsonPath("$.newEmail").value(owner.email()));

        var message = steps.onlyEmailTo(owner.email());
        assertThat(message.subject()).isEqualTo("You already have an account");
        assertThat(message.button().address()).endsWith("/login");
        assertThat(message.paragraphs()).noneMatch(text -> text.contains(user.email()));
    }

    @Test
    void theAddressMayBeTakenBeforeTheLinkIsOpened() throws Exception {
        var token = steps.askAndGetToken(user, newEmail);
        insertAccount(newEmail, true);

        steps.confirm(user, token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_EMAIL_CHANGE_LINK"));

        assertThat(steps.savedEmailOf(user.id())).isEqualTo(user.email());
    }

    // Nobody has proved that the address is theirs, and nobody can log in to such an account.
    @Test
    void anUnconfirmedSignUpDoesNotBlockTheOwnerOfTheAddress() throws Exception {
        var token = steps.askAndGetToken(user, newEmail);
        var signUp = insertAccount(newEmail, false);

        steps.confirm(user, token).andExpect(status().isNoContent());

        assertThat(steps.savedEmailOf(user.id())).isEqualTo(newEmail);
        assertThat(jdbc.sql("SELECT count(*) FROM accounts WHERE id = ?")
                        .param(signUp)
                        .query(Integer.class)
                        .single())
                .isZero();
    }

    @Test
    void onlyOneOfTwoUsersGetsTheSameAddress() throws Exception {
        var other = users.createAndLogIn();
        var token = steps.askAndGetToken(user, newEmail);
        steps.ask(other, newEmail, PASSWORD).andExpect(status().isAccepted());
        await().untilAsserted(() -> assertThat(emails.sentTo(newEmail)).hasSize(2));
        var otherToken = EmailChangeSteps.tokenIn(emails.sentTo(newEmail).getLast());

        try (var threads = Executors.newFixedThreadPool(2)) {
            var first = threads.submit(() -> statusOfConfirm(user, token));
            var second = threads.submit(() -> statusOfConfirm(other, otherToken));

            assertThat(new int[] {first.get(), second.get()}).containsExactlyInAnyOrder(204, 400);
        }
    }

    // Confirm the new address

    @Test
    void theNewEmailWorksAfterTheConfirmation() throws Exception {
        var phone = users.logInAgain(user, "A phone");

        steps.confirm(user, steps.askAndGetToken(user, newEmail)).andExpect(status().isNoContent());

        steps.logIn(newEmail, PASSWORD).andExpect(status().isNoContent());
        steps.logIn(user.email(), PASSWORD).andExpect(jsonPath("$.code").value("WRONG_LOGIN"));
        steps.show(user)
                .andExpect(jsonPath("$.newEmail").isEmpty())
                .andExpect(jsonPath("$.nextChangeAt").isNotEmpty());

        // The password is still the same, so nobody has to log in again.
        assertThat(steps.statusOfMe(user)).isEqualTo(200);
        assertThat(steps.statusOfMe(phone)).isEqualTo(200);
    }

    // Otherwise a typing mistake would give the whole account to a stranger.
    @Test
    void someoneElseCannotUseTheLink() throws Exception {
        var token = steps.askAndGetToken(user, newEmail);
        var stranger = users.createAndLogIn();

        steps.confirm(stranger, token)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("LINK_OF_ANOTHER_ACCOUNT"));

        assertThat(steps.savedEmailOf(user.id())).isEqualTo(user.email());
        assertThat(steps.savedEmailOf(stranger.id())).isEqualTo(stranger.email());

        // The link still works for its owner.
        steps.confirm(user, token).andExpect(status().isNoContent());
    }

    @Test
    void theLinkWorksOnce() throws Exception {
        var token = steps.askAndGetToken(user, newEmail);
        steps.confirm(user, token).andExpect(status().isNoContent());

        steps.confirm(user, token).andExpect(jsonPath("$.code").value("INVALID_EMAIL_CHANGE_LINK"));
    }

    @Test
    void theLinkStopsAfterOneDay() throws Exception {
        var token = steps.askAndGetToken(user, newEmail);
        assertThat(jdbc.sql(
                                "SELECT expires_at - created_at = interval '24 hours' FROM email_changes WHERE account_id = ?")
                        .param(user.id())
                        .query(Boolean.class)
                        .single())
                .isTrue();
        jdbc.sql("""
                        UPDATE email_changes
                        SET created_at = created_at - interval '1 day', expires_at = expires_at - interval '1 day'
                        WHERE account_id = ?
                        """).param(user.id()).update();

        steps.show(user).andExpect(jsonPath("$.newEmail").isEmpty());
        steps.confirm(user, token).andExpect(jsonPath("$.code").value("INVALID_EMAIL_CHANGE_LINK"));
    }

    // Someone else may have started the change with the old password.
    @Test
    void aNewPasswordCancelsAWaitingChange() throws Exception {
        steps.askAndGetToken(user, newEmail);

        var session = changePassword(PASSWORD)
                .andExpect(status().isNoContent())
                .andReturn()
                .getResponse()
                .getCookie("__Host-session");

        steps.show(new TestUser(user.id(), user.email(), session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newEmail").isEmpty());
    }

    @Test
    void aForgottenPasswordCancelsAWaitingChange() throws Exception {
        steps.askAndGetToken(user, newEmail);

        steps.send(post("/api/v1/auth/reset-password"), Map.of("token", resetToken(), "newPassword", "a new password"))
                .andExpect(status().isNoContent());

        assertThat(countOf("email_changes")).isZero();
    }

    // It was sent to the old inbox, and maybe the user has lost it.
    @Test
    void anOlderResetLinkStopsWorking() throws Exception {
        var resetToken = resetToken();

        steps.confirm(user, steps.askAndGetToken(user, newEmail)).andExpect(status().isNoContent());

        steps.send(post("/api/v1/auth/reset-password"), Map.of("token", resetToken, "newPassword", "a new password"))
                .andExpect(jsonPath("$.code").value("INVALID_RESET_LINK"));
    }

    @Test
    void keepsPasswordsAndCodesOutOfTheLogs(CapturedOutput output) throws Exception {
        steps.ask(user, newEmail, "my-wrong-secret");
        var token = steps.askAndGetToken(user, newEmail);
        steps.confirm(user, token);

        assertThat(output).doesNotContain("my-wrong-secret", PASSWORD, token, newEmail);
    }

    // Helpers

    private int statusOfConfirm(TestUser user, String token) throws Exception {
        return steps.confirm(user, token).andReturn().getResponse().getStatus();
    }

    private ResultActions changePassword(String currentPassword) throws Exception {
        return steps.send(
                patch("/api/v1/accounts/me/password").cookie(user.session()),
                Map.of("currentPassword", currentPassword, "newPassword", "another good password"));
    }

    private String resetToken() throws Exception {
        steps.send(post("/api/v1/auth/forgot-password"), Map.of("email", user.email()))
                .andExpect(status().isAccepted());

        return EmailChangeSteps.tokenIn(steps.onlyEmailTo(user.email()));
    }

    private UUID insertAccount(String email, boolean isConfirmed) {
        return jdbc.sql("""
                        INSERT INTO accounts (email, name, password_hash, email_verified_at)
                        VALUES (?, 'Someone', 'a hash', CASE WHEN ? THEN now() END) RETURNING id
                        """).params(email, isConfirmed).query(UUID.class).single();
    }

    private int countOf(String table) {
        return jdbc.sql("SELECT count(*) FROM " + table + " WHERE account_id = ?")
                .param(user.id())
                .query(Integer.class)
                .single();
    }
}
