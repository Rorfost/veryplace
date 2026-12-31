package com.veryplace.account.internal.emailchange;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.email.EmailMessage;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

/** What a user does to change the email, step by step. */
@TestComponent
@RequiredArgsConstructor
public class EmailChangeSteps {

    static final String CHANGE = "/api/v1/accounts/me/email-change";
    static final String CONFIRM = "/api/v1/auth/confirm-email-change";
    static final String UNDO = "/api/v1/auth/undo-email-change";

    private final MockMvc mvc;
    private final JsonMapper json;
    private final JdbcClient jdbc;
    private final FakeEmailSender emails;

    ResultActions ask(TestUser user, String newEmail, String currentPassword) throws Exception {
        return send(
                post(CHANGE).cookie(user.session()), Map.of("newEmail", newEmail, "currentPassword", currentPassword));
    }

    ResultActions show(TestUser user) throws Exception {
        return mvc.perform(get(CHANGE).cookie(user.session()));
    }

    ResultActions cancel(TestUser user) throws Exception {
        return mvc.perform(delete(CHANGE).cookie(user.session()).with(csrf().asHeader()));
    }

    ResultActions confirm(TestUser user, String token) throws Exception {
        return send(post(CONFIRM).cookie(user.session()), Map.of("token", token));
    }

    ResultActions undo(String token, String newPassword) throws Exception {
        return send(post(UNDO), Map.of("token", token, "newPassword", newPassword));
    }

    /** Asks for the change and returns the code from the email. */
    String askAndGetToken(TestUser user, String newEmail) throws Exception {
        ask(user, newEmail, TestUsers.PASSWORD).andExpect(status().isAccepted());

        return tokenIn(onlyEmailTo(newEmail));
    }

    /** Changes the email and returns the code that takes the old one back. */
    String changeAndGetUndoToken(TestUser user, String newEmail) throws Exception {
        confirm(user, askAndGetToken(user, newEmail)).andExpect(status().isNoContent());

        return tokenIn(onlyEmailTo(user.email()));
    }

    ResultActions logIn(String email, String password) throws Exception {
        return send(post("/api/v1/auth/login"), Map.of("email", email, "password", password));
    }

    ResultActions send(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return mvc.perform(request.with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    int statusOfMe(TestUser user) throws Exception {
        return mvc.perform(get("/api/v1/accounts/me").cookie(user.session()))
                .andReturn()
                .getResponse()
                .getStatus();
    }

    EmailMessage onlyEmailTo(String address) {
        await().untilAsserted(() -> assertThat(emails.sentTo(address)).hasSize(1));

        return emails.sentTo(address).getFirst();
    }

    /** The email from the database, so a wrong answer of the API cannot hide a mistake. */
    String savedEmailOf(UUID accountId) {
        return jdbc.sql("SELECT email FROM accounts WHERE id = ?")
                .param(accountId)
                .query(String.class)
                .single();
    }

    static String tokenIn(EmailMessage message) {
        var link = message.button().address();

        return link.substring(link.indexOf('=') + 1);
    }

    static String newAddress() {
        return UUID.randomUUID() + "@example.com";
    }
}
