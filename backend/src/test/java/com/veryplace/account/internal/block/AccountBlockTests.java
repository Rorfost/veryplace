package com.veryplace.account.internal.block;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountBlockReason;
import com.veryplace.account.AccountService;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.AccountTestConfiguration.FakeEmailSender;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.account.UserActions;
import com.veryplace.common.SupportProperties;
import com.veryplace.email.EmailMessage;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

/** What a blocked user can still see and do. The tests of the admin module check who can block somebody. */
@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class AccountBlockTests {

    private static final String FORGOT_PASSWORD = "/api/v1/auth/forgot-password";
    private static final String RESET_PASSWORD = "/api/v1/auth/reset-password";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JsonMapper json;

    @Autowired
    TestUsers users;

    @Autowired
    UserActions actions;

    @Autowired
    AccountService accounts;

    @Autowired
    FakeEmailSender emails;

    TestUser asha;

    @BeforeEach
    void logIn() throws Exception {
        asha = users.createAndLogIn();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
                    SPAM      | somebody used it for spam.
                    PHISHING  | somebody used it to steal data from people.
                    HARMFUL   | somebody used it to share something harmful.
                    OTHER     | somebody used it against our rules.
                    """)
    void theEmailAndTheLoginGiveTheSameReason(AccountBlockReason reason, String text) throws Exception {
        actions.block(asha.id(), reason);

        String why = "We blocked your account, because it looks like " + text;
        assertThat(newestEmail(1).paragraphs()).startsWith(why);
        assertThat(messageOfLogin()).startsWith(why);
    }

    /** VeryPlace can run without a support address. */
    @Test
    void saysNothingAboutHelpWithoutAnAddress() {
        BlockExplanation explanation = new BlockExplanation(new SupportProperties(""));

        assertThat(explanation.forReason(AccountBlockReason.SPAM))
                .containsExactly("We blocked your account, because it looks like somebody used it for spam.");
    }

    /** Otherwise everybody could check which accounts are blocked. */
    @Test
    void aWrongPasswordDoesNotShowTheBlock() throws Exception {
        actions.block(asha.id(), AccountBlockReason.SPAM);

        send("/api/v1/auth/login", Map.of("email", asha.email(), "password", "wrong password"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WRONG_LOGIN"));
    }

    @Test
    void theRestOfTheAppDoesNotFindABlockedAccount() {
        actions.block(asha.id(), AccountBlockReason.SPAM);

        assertThat(accounts.findById(asha.id())).isEmpty();
        assertThat(accounts.hasConfirmedEmail(asha.id(), asha.email())).isFalse();

        actions.unblock(asha.id());

        assertThat(accounts.findById(asha.id())).isPresent();
        assertThat(accounts.hasConfirmedEmail(asha.id(), asha.email())).isTrue();
    }

    // Links in emails

    /** Also after the block. Whoever has the old link must not get in with it. */
    @Test
    void anOldLinkForANewPasswordNeverWorksAgain() throws Exception {
        send(FORGOT_PASSWORD, Map.of("email", asha.email())).andExpect(status().isAccepted());
        String token = newestEmail(1).button().address().split("#token=")[1];

        actions.block(asha.id(), AccountBlockReason.SPAM);
        actions.unblock(asha.id());

        send(RESET_PASSWORD, Map.of("token", token, "newPassword", "a brand new secret"))
                .andExpect(status().isBadRequest());
    }

    /** The page does not mention the block, because everybody can type this email. The owner got an email about it. */
    @Test
    void forgotPasswordSendsNothing() throws Exception {
        actions.block(asha.id(), AccountBlockReason.SPAM);
        newestEmail(1);

        send(FORGOT_PASSWORD, Map.of("email", asha.email())).andExpect(status().isAccepted());

        noMoreEmails(1);
    }

    /** Somebody with a blocked account cannot start again with the same email. */
    @Test
    void theEmailStaysTaken() throws Exception {
        actions.block(asha.id(), AccountBlockReason.SPAM);
        newestEmail(1);

        send("/api/v1/auth/signup", Map.of("name", "Asha", "email", asha.email(), "password", "a brand new secret"))
                .andExpect(status().isAccepted())
                .andExpect(header().doesNotExist("Set-Cookie"));

        assertThat(jdbc.sql("SELECT count(*) FROM accounts WHERE email = ?")
                        .param(asha.email())
                        .query(Integer.class)
                        .single())
                .isOne();
        assertThat(messageOfLogin()).startsWith("We blocked your account");
    }

    // The table

    /** So the app can always tell the user why. */
    @Test
    void theTableRefusesABlockWithoutAReason() {
        assertThatThrownBy(() -> change("blocked_at = now()")).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> change("block_reason = 'SPAM'")).isInstanceOf(DataIntegrityViolationException.class);
    }

    private void change(String values) {
        jdbc.sql("UPDATE accounts SET " + values + " WHERE id = ?")
                .param(asha.id())
                .update();
    }

    private String messageOfLogin() throws Exception {
        String answer = send("/api/v1/auth/login", Map.of("email", asha.email(), "password", TestUsers.PASSWORD))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_BLOCKED"))
                .andExpect(header().doesNotExist("Set-Cookie"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        return json.readTree(answer).get("detail").asString();
    }

    private ResultActions send(String address, Map<String, String> body) throws Exception {
        return mvc.perform(post(address)
                .with(csrf().asHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    /** Emails are sent in the background, so wait until this many have arrived. */
    private EmailMessage newestEmail(int count) {
        await().untilAsserted(() -> assertThat(emails.sentTo(asha.email())).hasSize(count));

        return emails.sentTo(asha.email()).getLast();
    }

    private void noMoreEmails(int count) {
        await().during(Duration.ofMillis(500))
                .untilAsserted(() -> assertThat(emails.sentTo(asha.email())).hasSize(count));
    }
}
