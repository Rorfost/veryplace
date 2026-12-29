package com.veryplace.account.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class})
@SpringBootTest
@AutoConfigureMockMvc
class AccountRateLimitTests {

    private static final String SIGN_UP = "/api/v1/auth/signup";
    private static final String NEW_LINK = "/api/v1/auth/resend-verification";
    private static final String CONFIRM = "/api/v1/auth/verify-email";
    private static final String FORGOT = "/api/v1/auth/forgot-password";
    private static final String RESET = "/api/v1/auth/reset-password";
    private static final String UNDO_EMAIL_CHANGE = "/api/v1/auth/undo-email-change";
    private static final String PASSWORD = "correct horse battery";

    private final String email = UUID.randomUUID() + "@example.com";
    private final String address = AccountTestConfiguration.newAddress();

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

    @Test
    void limitsSignUpsFromOneAddress() throws Exception {
        for (int i = 0; i < 30; i++) {
            signUp(address, UUID.randomUUID() + "@example.com").andExpect(status().isAccepted());
        }
        clearInvocations(passwordEncoder);

        assertRefused(signUp(address, email));

        // Hashing is slow, so a refused sign-up must stop before it.
        verify(passwordEncoder, never()).encode(any());
        signUp(AccountTestConfiguration.newAddress(), email).andExpect(status().isAccepted());
    }

    @Test
    void limitsNewLinksFromOneAddress() throws Exception {
        for (int i = 0; i < 30; i++) {
            send(address, NEW_LINK, Map.of("email", email)).andExpect(status().isAccepted());
        }

        assertRefused(send(address, NEW_LINK, Map.of("email", email)));
    }

    @Test
    void limitsConfirmationsFromOneAddress() throws Exception {
        var wrongLink = Map.of("token", "unknown", "password", PASSWORD);

        for (int i = 0; i < 60; i++) {
            send(address, CONFIRM, wrongLink).andExpect(status().isBadRequest());
        }

        assertRefused(send(address, CONFIRM, wrongLink));
    }

    @Test
    void sendsAtMostTenLinksPerDay() throws Exception {
        signUp(email);
        emailsReach(1);

        for (int i = 2; i <= 10; i++) {
            oneMinutePasses();
            signUp(email);
            emailsReach(i);
        }

        oneMinutePasses();
        signUp(email).andExpect(status().isAccepted());
        emailsStayAt(10);

        // The link from the last email must still work.
        send(CONFIRM, Map.of("token", lastToken(), "password", PASSWORD)).andExpect(status().isNoContent());
    }

    // Someone may press the button many times. Only emails that we really send may count.
    @Test
    void doesNotCountLinksThatWeDoNotSend() throws Exception {
        signUp(email);
        emailsReach(1);

        for (int i = 0; i < 15; i++) {
            send(NEW_LINK, Map.of("email", email));
        }
        emailsStayAt(1);

        oneMinutePasses();
        send(NEW_LINK, Map.of("email", email));
        emailsReach(2);
    }

    @Test
    void tellsTheOwnerAtMostThreeTimesPerDay() throws Exception {
        createConfirmedAccount();

        for (int i = 0; i < 6; i++) {
            signUp(email).andExpect(status().isAccepted());
        }

        emailsReach(3);
        emailsStayAt(3);
    }

    /** The answer shows if there is an account, so nobody may try many emails. */
    @Test
    void limitsPasswordResetLinksFromOneAddress() throws Exception {
        for (int i = 0; i < 30; i++) {
            send(address, FORGOT, Map.of("email", email)).andExpect(status().isNotFound());
        }

        assertRefused(send(address, FORGOT, Map.of("email", email)));
    }

    @ParameterizedTest
    @ValueSource(strings = {RESET, UNDO_EMAIL_CHANGE})
    void limitsNewPasswordsFromOneAddress(String page) throws Exception {
        var wrongLink = Map.of("token", "unknown", "newPassword", PASSWORD);

        for (int i = 0; i < 60; i++) {
            send(address, page, wrongLink).andExpect(status().isBadRequest());
        }

        assertRefused(send(address, page, wrongLink));
    }

    @Test
    void sendsAtMostTenPasswordResetLinksPerDay() throws Exception {
        createConfirmedAccount();

        send(FORGOT, Map.of("email", email));
        emailsReach(1);

        // These come too soon. They send nothing, so they must not count.
        for (int i = 0; i < 15; i++) {
            send(FORGOT, Map.of("email", email));
        }
        emailsStayAt(1);

        for (int i = 2; i <= 10; i++) {
            oneMinutePasses("password_resets");
            send(FORGOT, Map.of("email", email));
            emailsReach(i);
        }

        oneMinutePasses("password_resets");
        send(FORGOT, Map.of("email", email)).andExpect(status().isAccepted());
        emailsStayAt(10);

        // The link from the last email must still work.
        send(RESET, Map.of("token", lastToken(), "newPassword", PASSWORD)).andExpect(status().isNoContent());
    }

    private static void assertRefused(ResultActions result) throws Exception {
        result.andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"))
                .andExpect(jsonPath("$.detail").value("Too many tries. Wait a few minutes and try again."));
    }

    private ResultActions signUp(String email) throws Exception {
        return signUp(AccountTestConfiguration.newAddress(), email);
    }

    private ResultActions signUp(String address, String email) throws Exception {
        return send(address, SIGN_UP, Map.of("name", "Raj", "email", email, "password", PASSWORD));
    }

    private ResultActions send(String path, Map<String, String> body) throws Exception {
        return send(AccountTestConfiguration.newAddress(), path, body);
    }

    private ResultActions send(String address, String path, Map<String, String> body) throws Exception {
        return mvc.perform(post(path)
                .with(csrf().asHeader())
                .with(request -> {
                    request.setRemoteAddr(address);

                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private void createConfirmedAccount() {
        jdbc.sql("INSERT INTO accounts (email, name, email_verified_at) VALUES (?, 'Raj', now())")
                .param(email)
                .update();
    }

    private String lastToken() {
        var link = emails.sentTo(email).getLast().button().address();

        return link.substring(link.indexOf('=') + 1);
    }

    private void oneMinutePasses() {
        oneMinutePasses("email_verifications");
    }

    private void oneMinutePasses(String table) {
        jdbc.sql("""
                        UPDATE %s SET created_at = created_at - interval '1 minute'
                        WHERE account_id = (SELECT id FROM accounts WHERE email = ?)
                        """.formatted(table)).param(email).update();
    }

    private void emailsReach(int count) {
        await().untilAsserted(() -> assertThat(emails.sentTo(email)).hasSize(count));
    }

    /** Emails are sent in the background, so wait a little to be sure that no more come. */
    private void emailsStayAt(int count) {
        await().during(Duration.ofMillis(500))
                .untilAsserted(() -> assertThat(emails.sentTo(email)).hasSize(count));
    }
}
