package com.veryplace.account.internal.passwordchange;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.account.internal.shared.NewPasswords;
import jakarta.servlet.http.Cookie;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class})
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class PasswordChangeControllerTests {

    private static final String CHANGE = "/api/v1/accounts/me/password";
    private static final String PASSWORD = "correct horse battery";
    private static final String NEW_PASSWORD = "another good password";
    private static final int ONE_DAY = 24 * 60 * 60;
    private static final int THIRTY_DAYS = 30 * ONE_DAY;

    private final String email = UUID.randomUUID() + "@example.com";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JsonMapper json;

    @Autowired
    FakeEmailSender emails;

    @MockitoSpyBean
    PasswordEncoder passwordEncoder;

    @MockitoSpyBean
    NewPasswords newPasswords;

    UUID accountId;

    @BeforeEach
    void createAccount() {
        accountId = jdbc.sql("""
                        INSERT INTO accounts (email, name, password_hash, email_verified_at)
                        VALUES (?, 'Asha', ?, now()) RETURNING id
                        """)
                .params(email, passwordEncoder.encode(PASSWORD))
                .query(UUID.class)
                .single();
    }

    @Test
    void savesTheNewPassword() throws Exception {
        change(logIn(PASSWORD), PASSWORD, NEW_PASSWORD).andExpect(status().isNoContent());

        tryLogIn(NEW_PASSWORD).andExpect(status().isNoContent());
        tryLogIn(PASSWORD).andExpect(jsonPath("$.code").value("WRONG_LOGIN"));
    }

    // The logins

    @Test
    void onlyThisBrowserStaysLoggedInWithANewSession() throws Exception {
        var phone = logIn(PASSWORD);
        var laptop = logIn(PASSWORD);

        var newSession = session(change(laptop, PASSWORD, NEW_PASSWORD));

        assertThat(newSession.getValue()).isNotEqualTo(laptop.getValue());
        assertThat(statusOfMe(newSession)).isEqualTo(200);
        assertThat(statusOfMe(laptop)).isEqualTo(401);
        assertThat(statusOfMe(phone)).isEqualTo(401);
    }

    @ParameterizedTest
    @CsvSource({"false, " + ONE_DAY + ", -1", "true, " + THIRTY_DAYS + ", " + THIRTY_DAYS})
    void theNewLoginLastsAsLongAsTheOldOne(boolean keepLoggedIn, int secondsWithoutUse, int cookieSeconds)
            throws Exception {

        var session = session(tryLogIn(PASSWORD, keepLoggedIn));

        var newSession = session(change(session, PASSWORD, NEW_PASSWORD));

        assertThat(newSession.getMaxAge()).isEqualTo(cookieSeconds);
        assertThat(jdbc.sql("SELECT max_inactive_interval FROM spring_session WHERE principal_name = ?")
                        .param(accountId.toString())
                        .query(Integer.class)
                        .list())
                .containsExactly(secondsWithoutUse);
    }

    // Refused

    @Test
    void aWrongCurrentPasswordChangesNothing() throws Exception {
        var phone = logIn(PASSWORD);
        var laptop = logIn(PASSWORD);

        change(laptop, "wrong password", NEW_PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_CURRENT_PASSWORD"));

        assertThat(statusOfMe(phone)).isEqualTo(200);
        assertThat(statusOfMe(laptop)).isEqualTo(200);
        tryLogIn(PASSWORD).andExpect(status().isNoContent());

        // Slow, and it asks another service. Only someone who knows the password may start it.
        verify(newPasswords, never()).checkAndHash(any());
    }

    @ParameterizedTest
    @CsvSource({
        AccountTestConfiguration.LEAKED_PASSWORD + ", LEAKED_PASSWORD",
        PASSWORD + ", SAME_PASSWORD",
        "12345, VALIDATION_FAILED"
    })
    void refusesABadNewPassword(String newPassword, String code) throws Exception {
        var session = logIn(PASSWORD);

        change(session, PASSWORD, newPassword)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(code));

        assertThat(statusOfMe(session)).isEqualTo(200);
        tryLogIn(PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void needsBothPasswords() throws Exception {
        change(logIn(PASSWORD), "", "")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'currentPassword')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field == 'newPassword')]").exists());
    }

    // Otherwise anyone at an open laptop could add a password and come back later.
    @Test
    void aUserWithoutAPasswordCannotAddOneHere() throws Exception {
        var session = logIn(PASSWORD);
        jdbc.sql("UPDATE accounts SET password_hash = NULL WHERE id = ?")
                .param(accountId)
                .update();

        change(session, PASSWORD, NEW_PASSWORD)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NO_PASSWORD"));

        tryLogIn(NEW_PASSWORD).andExpect(jsonPath("$.code").value("WRONG_LOGIN"));
    }

    @Test
    void doesNotReplaceAPasswordThatWasChosenAMomentAgo() throws Exception {
        var session = logIn(PASSWORD);
        var hashFromAnotherDevice = passwordEncoder.encode("from another device");

        doAnswer(check -> {
                    jdbc.sql("UPDATE accounts SET password_hash = ? WHERE id = ?")
                            .params(hashFromAnotherDevice, accountId)
                            .update();

                    return check.callRealMethod();
                })
                .when(newPasswords)
                .checkAndHash(NEW_PASSWORD);

        change(session, PASSWORD, NEW_PASSWORD).andExpect(jsonPath("$.code").value("WRONG_CURRENT_PASSWORD"));

        tryLogIn("from another device").andExpect(status().isNoContent());
    }

    @Test
    void stopsGuessingTheCurrentPassword() throws Exception {
        var session = logIn(PASSWORD);

        for (int i = 0; i < 10; i++) {
            change(session, "wrong " + i, NEW_PASSWORD).andExpect(status().isBadRequest());
        }
        clearInvocations(passwordEncoder);

        change(session, PASSWORD, NEW_PASSWORD)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));

        verify(passwordEncoder, never()).matches(any(), any());
    }

    // What else happens

    @Test
    void anOlderResetLinkStopsWorking() throws Exception {
        send(post("/api/v1/auth/forgot-password").with(csrf().asHeader()), Map.of("email", email));
        await().untilAsserted(() -> assertThat(emails.sentTo(email)).hasSize(1));
        var link = emails.sentTo(email).getFirst().button().address();

        change(logIn(PASSWORD), PASSWORD, NEW_PASSWORD).andExpect(status().isNoContent());

        var token = link.substring(link.indexOf('=') + 1);
        send(
                        post("/api/v1/auth/reset-password").with(csrf().asHeader()),
                        Map.of("token", token, "newPassword", "password of a stranger"))
                .andExpect(jsonPath("$.code").value("INVALID_RESET_LINK"));
    }

    @Test
    void tellsTheOwner() throws Exception {
        change(logIn(PASSWORD), PASSWORD, NEW_PASSWORD).andExpect(status().isNoContent());

        await().untilAsserted(() -> assertThat(emails.sentTo(email)).hasSize(1));

        var message = emails.sentTo(email).getFirst();
        assertThat(message.subject()).isEqualTo("Your password was changed");
        assertThat(message.paragraphs().getFirst())
                .contains("still logged in on that device", "logged out on all others");
        assertThat(message.button().address()).endsWith("/forgot-password");
    }

    @Test
    void keepsThePasswordsOutOfTheLogs(CapturedOutput output) throws Exception {
        var session = logIn(PASSWORD);

        change(session, "my-wrong-secret", "my-new-secret");
        change(session, "my-wrong-secret", "short");
        change(session, PASSWORD, NEW_PASSWORD);

        assertThat(output).doesNotContain(PASSWORD, NEW_PASSWORD, "my-wrong-secret", "my-new-secret");
    }

    // Helpers

    private ResultActions change(Cookie session, String currentPassword, String newPassword) throws Exception {
        return send(
                patch(CHANGE).with(csrf().asHeader()).cookie(session),
                Map.of("currentPassword", currentPassword, "newPassword", newPassword));
    }

    private Cookie logIn(String password) throws Exception {
        return session(tryLogIn(password));
    }

    private ResultActions tryLogIn(String password) throws Exception {
        return tryLogIn(password, false);
    }

    private ResultActions tryLogIn(String password, boolean keepLoggedIn) throws Exception {
        return send(
                post("/api/v1/auth/login").with(csrf().asHeader()),
                Map.of("email", email, "password", password, "keepLoggedIn", keepLoggedIn));
    }

    private int statusOfMe(Cookie session) throws Exception {
        return mvc.perform(get("/api/v1/accounts/me").cookie(session))
                .andReturn()
                .getResponse()
                .getStatus();
    }

    private ResultActions send(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private static Cookie session(ResultActions answer) throws Exception {
        return answer.andExpect(status().isNoContent())
                .andReturn()
                .getResponse()
                .getCookie("__Host-session");
    }
}
