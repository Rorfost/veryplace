package com.veryplace.account.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.authentication.password.CompromisedPasswordDecision;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@Import({TestcontainersConfiguration.class, AccountControllerTests.FakeLeakedPasswords.class})
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class AccountControllerTests {

    private static final String PASSWORD = "correct horse battery";
    private static final String LEAKED_PASSWORD = "123456";

    // A new email for each test, because these tests really save their accounts.
    private final String email = UUID.randomUUID() + "@example.com";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TransactionTemplate transaction;

    @Autowired
    JsonMapper json;

    @MockitoSpyBean
    PasswordEncoder passwordEncoder;

    @Test
    void createsAnAccount() throws Exception {
        signUp("  Raj  ", " " + email.toUpperCase() + " ", PASSWORD)
                .andExpect(status().isAccepted())
                .andExpect(content().string(""));

        assertThat(accountsWith(email))
                .singleElement()
                .satisfies(account -> assertThat(account)
                        .containsEntry("name", "Raj")
                        .containsEntry("email_verified_at", null)
                        .containsEntry("deleted_at", null));
    }

    @Test
    void savesOnlyAHashOfThePassword() throws Exception {
        signUp("Raj", email, PASSWORD);

        var hash = (String) accountsWith(email).getFirst().get("password_hash");

        assertThat(hash).startsWith("{bcrypt}").doesNotContain(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, hash)).isTrue();
        assertThat(passwordEncoder.matches("wrong password", hash)).isFalse();
    }

    @Test
    void doesNotLogTheUserIn() throws Exception {
        signUp("Raj", email, PASSWORD).andExpect(cookie().doesNotExist("__Host-session"));
    }

    @Test
    void needsTheCsrfToken() throws Exception {
        mvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("name", "Raj", "email", email, "password", PASSWORD))))
                .andExpect(status().isForbidden());

        assertThat(accountsWith(email)).isEmpty();
    }

    @ParameterizedTest
    @MethodSource
    void refusesWrongFields(String name, String email, String password, String wrongField) throws Exception {
        signUp(name, email, password)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[*].field").value(contains(wrongField)));
    }

    @Test
    void explainsWhatIsWrongWithThePassword() throws Exception {
        signUp("Raj", email, "12345")
                .andExpect(jsonPath("$.errors[*].message").value(contains("must have at least 6 characters")));

        signUp("Raj", email, "a".repeat(73))
                .andExpect(jsonPath("$.errors[*].message").value(contains("is too long")));
    }

    // Some text patterns become extremely slow for long text, and anyone can call this address.
    @ParameterizedTest
    @MethodSource
    void answersQuicklyForVeryLongText(String text) {
        assertTimeoutPreemptively(
                Duration.ofSeconds(3), () -> signUp(text, text, text).andExpect(status().isBadRequest()));
    }

    static Stream<String> answersQuicklyForVeryLongText() {
        return Stream.of("a" + " ".repeat(300_000) + "a", "a@" + ".a".repeat(150_000) + " a");
    }

    static Stream<Arguments> refusesWrongFields() {
        var email = "raj@example.com";

        return Stream.of(
                Arguments.of(null, email, PASSWORD, "name"),
                Arguments.of("   ", email, PASSWORD, "name"),
                // A space that people cannot see, but Java's own trim() keeps.
                Arguments.of("\u00a0", email, PASSWORD, "name"),
                Arguments.of("a".repeat(101), email, PASSWORD, "name"),
                Arguments.of("Raj\r\nBcc: someone", email, PASSWORD, "name"),
                Arguments.of("Raj\u0000", email, PASSWORD, "name"),
                Arguments.of("Raj", null, PASSWORD, "email"),
                Arguments.of("Raj", "", PASSWORD, "email"),
                Arguments.of("Raj", "no-at-sign", PASSWORD, "email"),
                Arguments.of("Raj", "raj@localhost", PASSWORD, "email"),
                Arguments.of("Raj", "\"two words\"@example.com", PASSWORD, "email"),
                Arguments.of("Raj", longEmail(255), PASSWORD, "email"),
                Arguments.of("Raj", email, null, "password"),
                Arguments.of("Raj", email, "12345", "password"),
                Arguments.of("Raj", email, "a".repeat(73), "password"),
                // Each Hindi letter needs 3 bytes.
                Arguments.of("Raj", email, "न".repeat(25), "password"));
    }

    @ParameterizedTest
    @MethodSource
    void acceptsTheShortestAndLongestPassword(String password) throws Exception {
        signUp("Raj", email, password).andExpect(status().isAccepted());

        assertThat(accountsWith(email)).hasSize(1);
    }

    static Stream<String> acceptsTheShortestAndLongestPassword() {
        return Stream.of("k7#pQz", "a".repeat(72), "न".repeat(24));
    }

    @Test
    void acceptsTheLongestNameAndEmail() throws Exception {
        var longEmail = longEmail(254);

        signUp("न".repeat(100), longEmail, PASSWORD).andExpect(status().isAccepted());

        assertThat(accountsWith(longEmail)).hasSize(1);
    }

    @Test
    void neverShowsThePassword(CapturedOutput output) throws Exception {
        signUp("", email, PASSWORD).andExpect(status().isBadRequest());

        var body = signUp("Raj", email, "short").andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain("short");
        assertThat(output).doesNotContain(PASSWORD);
        assertThat(new CreateAccountRequest("Raj", email, PASSWORD).toString()).doesNotContain(PASSWORD);
    }

    @Test
    void refusesALeakedPassword() throws Exception {
        signUp("Raj", email, LEAKED_PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("LEAKED_PASSWORD"))
                .andExpect(jsonPath("$.detail").value("This password was found in a data leak. Choose another one."));

        assertThat(accountsWith(email)).isEmpty();
    }

    @Test
    void givesTheSameAnswerForAUsedEmail() throws Exception {
        signUp("Raj", email, PASSWORD);
        var before = accountsWith(email);

        signUp("Someone else", email.toUpperCase(), "another password")
                .andExpect(status().isAccepted())
                .andExpect(content().string(""));

        assertThat(accountsWith(email)).isEqualTo(before).hasSize(1);
    }

    @Test
    void givesTheSameAnswerForADeletedAccount() throws Exception {
        signUp("Raj", email, PASSWORD);
        jdbc.sql("UPDATE accounts SET deleted_at = now() WHERE email = ?")
                .param(email)
                .update();
        var before = accountsWith(email);

        signUp("Raj", email, "another password")
                .andExpect(status().isAccepted())
                .andExpect(content().string(""));

        assertThat(accountsWith(email)).isEqualTo(before).hasSize(1);
    }

    // Hashing is slow on purpose. Without it, a faster answer would reveal that the email is used.
    @Test
    void doesTheSameSlowWorkForAUsedEmail() throws Exception {
        signUp("Raj", email, PASSWORD);
        clearInvocations(passwordEncoder);

        signUp("Raj", email, PASSWORD);

        verify(passwordEncoder).encode(any());
    }

    @Test
    void createsOneAccountForTwoSignUpsAtTheSameMoment(CapturedOutput output) throws Exception {
        var secondSignUp = new CompletableFuture<ResultActions>();

        transaction.executeWithoutResult(status -> {
            // Not finished yet, so the second sign-up cannot see it and also tries to save.
            jdbc.sql("INSERT INTO accounts (email, name) VALUES (?, 'First')")
                    .param(email)
                    .update();

            secondSignUp.completeAsync(() -> signUpUnchecked("Second", email, PASSWORD));

            await().until(this::someoneWaitsForTheDatabase);
        });

        secondSignUp.get().andExpect(status().isAccepted()).andExpect(content().string(""));

        assertThat(accountsWith(email))
                .singleElement()
                .satisfies(account -> assertThat(account).containsEntry("name", "First"));
        // PostgreSQL adds the values of the row to its error message.
        assertThat(output).doesNotContain(email);
    }

    private ResultActions signUp(String name, String email, String password) throws Exception {
        var request =
                json.createObjectNode().put("name", name).put("email", email).put("password", password);

        return mvc.perform(post("/api/v1/accounts")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(request.toString()));
    }

    private ResultActions signUpUnchecked(String name, String email, String password) {
        try {
            return signUp(name, email, password);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private boolean someoneWaitsForTheDatabase() {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM pg_stat_activity WHERE wait_event_type = 'Lock')")
                .query(Boolean.class)
                .single();
    }

    private List<Map<String, Object>> accountsWith(String email) {
        return jdbc.sql("SELECT * FROM accounts WHERE email = ?")
                .param(email)
                .query()
                .listOfRows();
    }

    private static String longEmail(int length) {
        var domain = "@" + "d".repeat(63) + "." + "e".repeat(63) + "." + "f".repeat(63) + ".com";

        return "a".repeat(length - domain.length()) + domain;
    }

    // The tests must not call the real service.
    @TestConfiguration(proxyBeanMethods = false)
    static class FakeLeakedPasswords {

        @Bean
        @Primary
        CompromisedPasswordChecker fakeLeakedPasswordChecker() {
            return password -> new CompromisedPasswordDecision(LEAKED_PASSWORD.equals(password));
        }
    }
}
