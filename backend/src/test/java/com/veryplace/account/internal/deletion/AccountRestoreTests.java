package com.veryplace.account.internal.deletion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class, DeletionSteps.class})
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class AccountRestoreTests {

    @Autowired
    TestUsers users;

    @Autowired
    DeletionSteps steps;

    @Autowired
    JdbcClient jdbc;

    TestUser user;

    @BeforeEach
    void logIn() throws Exception {
        user = users.createAndLogIn();
    }

    // The link

    @Test
    void bringsTheAccountBack() throws Exception {
        var token = steps.deleteAndGetToken(user);

        // The user still has to log in.
        steps.restore(token).andExpect(status().isNoContent()).andExpect(header().doesNotExist("Set-Cookie"));

        assertThat(steps.isDeleted(user.id())).isFalse();
        assertThat(steps.lastEntryOf(user.id())).contains("ACCOUNT_RESTORED");
        assertThat(steps.statusOfMe(user)).isEqualTo(401);
        steps.logIn(user, TestUsers.PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void savesOnlyAHashOfTheCodeUntilTheLastDay() throws Exception {
        var token = steps.deleteAndGetToken(user);
        var hash = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));

        var saved = jdbc.sql("""
                        SELECT r.token_hash, abs(extract(epoch FROM r.expires_at - a.deleted_at - interval '30 days')) < 1 AS same_end
                        FROM account_restores r JOIN accounts a ON a.id = r.account_id WHERE a.id = ?
                        """).param(user.id()).query().singleRow();

        assertThat(saved).containsEntry("token_hash", hash).containsEntry("same_end", true);
    }

    @Test
    void theLinkWorksOnlyOnce() throws Exception {
        var token = steps.deleteAndGetToken(user);
        steps.restore(token).andExpect(status().isNoContent());

        assertRefused(token);
        assertThat(steps.count("account_restores", user.id())).isZero();
    }

    @Test
    void anOldLinkDoesNotRestoreTheNextDeletion() throws Exception {
        var oldToken = steps.deleteAndGetToken(user);
        steps.restore(oldToken).andExpect(status().isNoContent());

        var again = users.logInAgain(user, "A test");
        steps.delete(again).andExpect(status().isOk());
        var newToken = DeletionSteps.tokenIn(steps.newestEmailTo(user, 2));

        assertRefused(oldToken);
        steps.restore(newToken).andExpect(status().isNoContent());
    }

    @Test
    void worksOnTheLastDayButNotLater() throws Exception {
        var token = steps.deleteAndGetToken(user);

        steps.timePasses(user, Duration.ofDays(30).plusSeconds(1));
        assertRefused(token);

        steps.timePasses(user, Duration.ofHours(-1));
        steps.restore(token).andExpect(status().isNoContent());
    }

    @Test
    void refusesAnUnknownLink() throws Exception {
        steps.delete(user).andExpect(status().isOk());

        assertRefused("unknown");
        steps.restore("").andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        assertThat(steps.isDeleted(user.id())).isTrue();
    }

    @Test
    void onlyOneOfManyRequestsAtTheSameMomentRestoresIt() throws Exception {
        var token = steps.deleteAndGetToken(user);

        var answers = IntStream.range(0, 5)
                .mapToObj(_ -> CompletableFuture.supplyAsync(() -> statusOfRestore(token)))
                .toList()
                .stream()
                .map(CompletableFuture::join)
                .toList();

        assertThat(answers).containsOnlyOnce(204).contains(400);
        assertThat(jdbc.sql("SELECT count(*) FROM security_events WHERE account_id = ? AND kind = 'ACCOUNT_RESTORED'")
                        .param(user.id())
                        .query(Integer.class)
                        .single())
                .isOne();
    }

    // A new link

    @Test
    void theLoginSendsANewLink() throws Exception {
        var oldToken = deletedSomeTimeAgo();

        steps.logIn(user, TestUsers.PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DELETED"))
                .andExpect(header().doesNotExist("Set-Cookie"));

        var message = steps.newestEmailTo(user, 2);
        assertThat(message.subject()).isEqualTo("Restore your account");
        assertRefused(oldToken);
        steps.restore(DeletionSteps.tokenIn(message)).andExpect(status().isNoContent());
    }

    @Test
    void aWrongPasswordShowsAndSendsNothing() throws Exception {
        deletedSomeTimeAgo();

        steps.logIn(user, "wrong password")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_LOGIN"));

        steps.emailsStayAt(user, 1);
    }

    // The pages look the same as for every other email. Only the inbox shows the difference.
    @Test
    void forgotPasswordSendsANewLink() throws Exception {
        deletedSomeTimeAgo();

        steps.send(post("/api/v1/auth/forgot-password"), Map.of("email", user.email()))
                .andExpect(status().isAccepted())
                .andExpect(content().string(""));

        assertThat(steps.newestEmailTo(user, 2).subject()).isEqualTo("Restore your account");
        assertThat(steps.count("password_resets", user.id())).isZero();
    }

    @Test
    void signingUpAgainSendsANewLink() throws Exception {
        deletedSomeTimeAgo();

        steps.send(
                        post("/api/v1/auth/signup"),
                        Map.of("name", "Someone", "email", user.email(), "password", "another good password"))
                .andExpect(status().isAccepted())
                .andExpect(content().string(""));

        assertThat(steps.newestEmailTo(user, 2).subject()).isEqualTo("Restore your account");

        // A stranger can sign up with any email, so nothing in the account may change.
        assertThat(steps.isDeleted(user.id())).isTrue();
        steps.logIn(user, "another good password").andExpect(jsonPath("$.code").value("WRONG_LOGIN"));
    }

    @Test
    void sendsAtMostOneLinkPerMinute() throws Exception {
        var token = steps.deleteAndGetToken(user);

        steps.logIn(user, TestUsers.PASSWORD).andExpect(jsonPath("$.code").value("ACCOUNT_DELETED"));

        steps.emailsStayAt(user, 1);
        steps.restore(token).andExpect(status().isNoContent());
    }

    @Test
    void sendsAtMostTenLinksPerDay() throws Exception {
        steps.deleteAndGetToken(user);

        for (int email = 2; email <= 11; email++) {
            steps.timePasses(user, Duration.ofMinutes(2));
            steps.send(post("/api/v1/auth/forgot-password"), Map.of("email", user.email()));
            steps.newestEmailTo(user, email);
        }

        steps.timePasses(user, Duration.ofMinutes(2));
        steps.send(post("/api/v1/auth/forgot-password"), Map.of("email", user.email()));

        steps.emailsStayAt(user, 11);
        // The link in the newest email still works.
        steps.restore(DeletionSteps.tokenIn(steps.newestEmailTo(user, 11))).andExpect(status().isNoContent());
    }

    // The account waits only for its removal now.
    @Test
    void afterThirtyDaysTheAccountLooksUnknown() throws Exception {
        steps.deleteAndGetToken(user);
        steps.timePasses(user, Duration.ofDays(30).plusSeconds(1));

        steps.logIn(user, TestUsers.PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_LOGIN"));
        steps.send(post("/api/v1/auth/forgot-password"), Map.of("email", user.email()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NO_ACCOUNT"));

        steps.emailsStayAt(user, 1);
    }

    @Test
    void keepsTheCodeOutOfTheLogs(CapturedOutput output) throws Exception {
        var token = steps.deleteAndGetToken(user);

        steps.restore(token + "x".repeat(100));
        steps.restore(token);

        assertThat(output).doesNotContain(token);
    }

    /** Long enough that a new link may be sent. Returns the code from the first email. */
    private String deletedSomeTimeAgo() throws Exception {
        var token = steps.deleteAndGetToken(user);
        steps.timePasses(user, Duration.ofMinutes(2));

        return token;
    }

    private void assertRefused(String token) throws Exception {
        steps.restore(token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RESTORE_LINK"));
    }

    private int statusOfRestore(String token) {
        try {
            return steps.restore(token).andReturn().getResponse().getStatus();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
