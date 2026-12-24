package com.veryplace.account.internal.settings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class SettingsControllerTests {

    private static final String SETTINGS = "/api/v1/accounts/me/settings";
    private static final String DARK = "{\"theme\": \"dark\"}";
    private static final String LIGHT = "{\"theme\": \"light\"}";

    private TestUser asha;
    private TestUser ravi;

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TransactionTemplate transaction;

    @BeforeEach
    void logIn() throws Exception {
        asha = users.createAndLogIn();
        ravi = users.createAndLogIn();
    }

    @Test
    void showsNoThemeBeforeTheFirstChoice() throws Exception {
        show(asha)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$.theme").value(nullValue()));

        assertThat(savedThemesOf(asha)).isEmpty();
    }

    @Test
    void savesTheThemeAndEveryLaterChange() throws Exception {
        change(asha, DARK)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.theme").value("dark"));
        show(asha).andExpect(jsonPath("$.theme").value("dark"));

        change(asha, LIGHT)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.theme").value("light"));
        show(asha).andExpect(jsonPath("$.theme").value("light"));

        assertThat(savedThemesOf(asha)).containsExactly("light");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"theme\": null}", "{\"language\": \"hi\"}"})
    void changesOnlyWhatTheRequestHas(String body) throws Exception {
        change(asha, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.theme").value(nullValue()));

        change(asha, DARK);

        change(asha, body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.theme").value("dark"));
        show(asha).andExpect(jsonPath("$.theme").value("dark"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"system\"", "\"DARK\"", "\"LIGHT\"", "\"\"", "\" \"", "0", "1", "true", "[]", "{}"})
    void refusesAnyOtherTheme(String theme) throws Exception {
        change(asha, DARK);

        change(asha, "{\"theme\": %s}".formatted(theme))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[*].field").value(contains("theme")));

        show(asha).andExpect(jsonPath("$.theme").value("dark"));
    }

    /** Nothing in the request can point to another account. */
    @Test
    void changesOnlyTheSettingsOfTheUserWhoIsLoggedIn() throws Exception {
        change(ravi, LIGHT);

        change(asha, """
                {"theme": "dark", "accountId": "%s", "id": "%s"}
                """.formatted(ravi.id(), ravi.id())).andExpect(status().isOk());

        show(asha).andExpect(jsonPath("$.theme").value("dark"));
        show(ravi).andExpect(jsonPath("$.theme").value("light"));
    }

    @Test
    void savesTwoFirstChangesAtTheSameMoment() throws Exception {
        var otherTab = new CompletableFuture<ResultActions>();

        transaction.executeWithoutResult(_ -> {
            jdbc.sql("SELECT id FROM accounts WHERE id = ? FOR UPDATE")
                    .param(asha.id())
                    .query(UUID.class)
                    .single();

            otherTab.completeAsync(() -> changeUnchecked(asha, DARK));
            await().until(this::someoneWaitsForTheDatabase);

            jdbc.sql("INSERT INTO account_settings (account_id, theme) VALUES (?, 'light')")
                    .param(asha.id())
                    .update();
        });

        otherTab.get().andExpect(status().isOk()).andExpect(jsonPath("$.theme").value("dark"));
        assertThat(savedThemesOf(asha)).containsExactly("dark");
    }

    @Test
    void asksForALoginWhenTheAccountWasDeleted() throws Exception {
        jdbc.sql("UPDATE accounts SET deleted_at = now() WHERE id = ?")
                .param(asha.id())
                .update();

        show(asha).andExpect(status().isUnauthorized());
        change(asha, DARK).andExpect(status().isUnauthorized());

        assertThat(savedThemesOf(asha)).isEmpty();
    }

    private ResultActions show(TestUser user) throws Exception {
        return mvc.perform(get(SETTINGS).with(user));
    }

    private ResultActions change(TestUser user, String body) throws Exception {
        return mvc.perform(patch(SETTINGS)
                .with(user)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions changeUnchecked(TestUser user, String body) {
        try {
            return change(user, body);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private List<String> savedThemesOf(TestUser user) {
        return jdbc.sql("SELECT theme FROM account_settings WHERE account_id = ?")
                .param(user.id())
                .query(String.class)
                .list();
    }

    private boolean someoneWaitsForTheDatabase() {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM pg_stat_activity WHERE wait_event_type = 'Lock')")
                .query(Boolean.class)
                .single();
    }
}
