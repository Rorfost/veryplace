package com.veryplace.account.internal.deletion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountService;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.account.internal.shared.SecurityHistory;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class, DeletionSteps.class})
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class AccountDeletionTests {

    @Autowired
    TestUsers users;

    @Autowired
    DeletionSteps steps;

    @Autowired
    AccountService accounts;

    @MockitoSpyBean
    SecurityHistory history;

    TestUser user;

    @BeforeEach
    void logIn() throws Exception {
        user = users.createAndLogIn();
    }

    @Test
    void deletesTheAccountAndSaysHowLongItCanComeBack() throws Exception {
        var answer = steps.delete(user)
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        var restorableUntil = Instant.parse(JsonPath.read(answer, "$.restorableUntil"));
        var inThirtyDays = Instant.now().plus(Duration.ofDays(30));
        assertThat(restorableUntil).isBetween(inThirtyDays.minus(Duration.ofMinutes(1)), inThirtyDays);

        assertThat(steps.isDeleted(user.id())).isTrue();
        // Other modules ask this service, so they do not show anything of a deleted account.
        assertThat(accounts.findById(user.id())).isEmpty();
        assertThat(steps.lastEntryOf(user.id())).contains("ACCOUNT_DELETED");
    }

    @Test
    void logsOutAllDevicesAndThisBrowserToo() throws Exception {
        var phone = users.logInAgain(user, "A phone");

        var cookie = steps.delete(user).andReturn().getResponse().getCookie("__Host-session");

        assertThat(cookie).isNotNull();
        assertThat(cookie.getMaxAge()).isZero();

        // A deleted account always answers 401. Only after it is back can we see that the old logins are really gone.
        steps.restore(DeletionSteps.tokenIn(steps.newestEmailTo(user, 1))).andExpect(status().isNoContent());

        assertThat(steps.statusOfMe(user)).isEqualTo(401);
        assertThat(steps.statusOfMe(phone)).isEqualTo(401);
    }

    @Test
    void keepsTheAccountsOfOthers() throws Exception {
        var someoneElse = users.createAndLogIn();

        steps.delete(user).andExpect(status().isOk());

        assertThat(steps.isDeleted(someoneElse.id())).isFalse();
        assertThat(steps.statusOfMe(someoneElse)).isEqualTo(200);
    }

    @Test
    void tellsTheOwnerHowToRestoreIt() throws Exception {
        steps.delete(user).andExpect(status().isOk());

        var message = steps.newestEmailTo(user, 1);
        assertThat(message.subject()).isEqualTo("Your account was deleted");
        assertThat(message.button().label()).isEqualTo("Restore my account");
        assertThat(DeletionSteps.tokenIn(message)).matches("[A-Za-z0-9_-]{43}");

        // Somewhere it is still the day before.
        var lastDay = Instant.now().plus(Duration.ofDays(30)).atOffset(ZoneOffset.ofHours(-12));
        assertThat(message.paragraphs().get(1))
                .contains("before "
                        + DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.UK).format(lastDay));
    }

    // An old link in the inbox must not open the account after it comes back.
    @Test
    void stopsTheOtherLinksOfTheAccount() throws Exception {
        steps.send(post("/api/v1/auth/forgot-password"), Map.of("email", user.email()));
        steps.newestEmailTo(user, 1);
        steps.send(
                        post("/api/v1/accounts/me/email-change").with(user),
                        Map.of("newEmail", UUID.randomUUID() + "@example.com", "currentPassword", TestUsers.PASSWORD))
                .andExpect(status().isAccepted());

        steps.delete(user).andExpect(status().isOk());

        assertThat(steps.count("password_resets", user.id())).isZero();
        assertThat(steps.count("email_changes", user.id())).isZero();
    }

    // Refused

    @Test
    void refusesAWrongPassword() throws Exception {
        steps.delete(user, Map.of("currentPassword", "wrong password"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_CURRENT_PASSWORD"));

        assertNothingHappened();
    }

    // Everyone can see a username, so it must never replace the password.
    @Test
    void theUsernameIsNotEnoughWithAPassword() throws Exception {
        var username = newUsername();
        steps.saveUsername(user.id(), username);

        steps.delete(user, Map.of("username", username))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_CURRENT_PASSWORD"));
        steps.delete(user, Map.of()).andExpect(jsonPath("$.code").value("WRONG_CURRENT_PASSWORD"));

        assertNothingHappened();
    }

    @Test
    void stopsGuessingThePassword() throws Exception {
        for (int i = 0; i < 10; i++) {
            steps.delete(user, Map.of("currentPassword", "wrong " + i)).andExpect(status().isBadRequest());
        }

        steps.delete(user)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));

        assertNothingHappened();
    }

    // Without a password

    @ParameterizedTest
    @ValueSource(strings = {"%s", "  %S "})
    void theUsernameDeletesAnAccountWithoutAPassword(String typed) throws Exception {
        var username = newUsername();
        steps.saveUsername(user.id(), username);
        steps.removePassword(user.id());

        steps.delete(user, Map.of("username", typed.formatted(username))).andExpect(status().isOk());

        assertThat(steps.isDeleted(user.id())).isTrue();
        steps.newestEmailTo(user, 1);
    }

    @Test
    void refusesAWrongUsername() throws Exception {
        steps.saveUsername(user.id(), newUsername());
        steps.removePassword(user.id());

        steps.delete(user, Map.of("username", newUsername()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_USERNAME"));
        steps.delete(user, Map.of()).andExpect(jsonPath("$.code").value("WRONG_USERNAME"));
        steps.delete(user).andExpect(jsonPath("$.code").value("NO_PASSWORD"));

        assertNothingHappened();
    }

    // All or nothing

    @Test
    void aFailureChangesNothing() throws Exception {
        doThrow(new IllegalStateException("Expected by the test")).when(history).record(any(), any());

        steps.delete(user).andExpect(status().isInternalServerError());

        assertNothingHappened();
    }

    @Test
    void keepsThePasswordOutOfTheLogs(CapturedOutput output) throws Exception {
        steps.delete(user, Map.of("currentPassword", "my-wrong-secret"));
        steps.delete(user, Map.of("currentPassword", "my-long-secret".repeat(10)));
        steps.delete(user);

        assertThat(output).doesNotContain("my-wrong-secret", "my-long-secret", TestUsers.PASSWORD);
    }

    private void assertNothingHappened() throws Exception {
        assertThat(steps.isDeleted(user.id())).isFalse();
        assertThat(steps.statusOfMe(user)).isEqualTo(200);
        steps.emailsStayAt(user, 0);
    }

    private static String newUsername() {
        return "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
    }
}
