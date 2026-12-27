package com.veryplace.feedback.internal.messages;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;

@Import({TestcontainersConfiguration.class, AccountTestConfiguration.class, TestUsers.class})
@SpringBootTest
@AutoConfigureMockMvc
class FeedbackControllerTests {

    private static final String CHROME_ON_WINDOWS =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Safari/537.36";

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    JsonMapper json;

    @Autowired
    RateLimiter rateLimiter;

    @Autowired
    FeedbackCleanup cleanup;

    @Autowired
    ScheduledTaskHolder scheduledTasks;

    TestUser asha;

    @BeforeEach
    void startEmpty() throws Exception {
        jdbc.sql("DELETE FROM feedback").update();

        asha = users.createAndLogIn();
    }

    @Test
    void savesTheMessageAndWhereTheUserWas() throws Exception {
        send(Map.of(
                        "kind", "PROBLEM",
                        "message", "  The list is empty.\nIt was fine yesterday \uD83D\uDE42 ",
                        "page", "/links",
                        "windowWidth", 1280,
                        "windowHeight", 720))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty());

        assertThat(saved())
                .singleElement()
                .satisfies(row -> assertThat(row)
                        .containsEntry("account_id", asha.id())
                        .containsEntry("kind", "PROBLEM")
                        .containsEntry("message", "The list is empty.\nIt was fine yesterday \uD83D\uDE42")
                        .containsEntry("page", "/links")
                        .containsEntry("browser", "Chrome")
                        .containsEntry("system", "Windows")
                        .containsEntry("window_width", 1280)
                        .containsEntry("window_height", 720));
    }

    @ParameterizedTest
    @ValueSource(strings = {"PROBLEM", "IDEA", "OTHER"})
    void aKindAndAMessageAreEnough(String kind) throws Exception {
        send(Map.of("kind", kind, "message", "Hello")).andExpect(status().isCreated());

        assertThat(saved())
                .singleElement()
                .satisfies(row -> assertThat(row)
                        .containsEntry("kind", kind)
                        .containsEntry("page", null)
                        .containsEntry("window_width", null));
    }

    /** The key of a secret comes after "#", and tokens can come after "?". */
    @ParameterizedTest
    @CsvSource({"/s/abc#the-key, /s/abc", "/files?search=salary, /files", "/links/1?a=1#b, /links/1", "/, /"})
    void neverSavesTheSecretPartOfAnAddress(String page, String savedPage) throws Exception {
        send(Map.of("kind", "IDEA", "message", "Hello", "page", page)).andExpect(status().isCreated());

        assertThat(saved()).singleElement().satisfies(row -> assertThat(row).containsEntry("page", savedPage));
    }

    /** The user cannot see or correct these. */
    @Test
    void aWrongPageOrWindowNeverStopsTheMessage() throws Exception {
        for (String page : List.of("", "links", "https://example.com/links", "/" + "a".repeat(500))) {
            jdbc.sql("DELETE FROM feedback").update();
            jdbc.sql("DELETE FROM rate_limits").update();

            send(Map.of(
                            "kind",
                            "OTHER",
                            "message",
                            "Hello",
                            "page",
                            page,
                            "windowWidth",
                            -1,
                            "windowHeight",
                            2_000_000))
                    .andExpect(status().isCreated());

            assertThat(saved())
                    .singleElement()
                    .satisfies(row -> assertThat(row)
                            .containsEntry("page", null)
                            .containsEntry("window_width", null)
                            .containsEntry("window_height", null));
        }
    }

    @Test
    void refusesAMessageThatIsEmptyOrTooLong() throws Exception {
        for (String message : List.of("", " \n ", "a".repeat(5001))) {
            send(Map.of("kind", "IDEA", "message", message))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].field").value("message"));
        }

        send(Map.of("kind", "IDEA", "message", "a".repeat(5000))).andExpect(status().isCreated());
        assertThat(saved()).hasSize(1);
    }

    @Test
    void refusesAKindThatDoesNotExist() throws Exception {
        send(Map.of("kind", "COMPLAINT", "message", "Hello"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("kind"));
        send(Map.of("message", "Hello"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("kind"));
    }

    @Test
    void oneUserCanSend5MessagesInOneHourAnd20InOneDay() throws Exception {
        useUp(new RateLimit("feedback-hour", 5, Duration.ofHours(1)));
        send(Map.of("kind", "IDEA", "message", "Hello")).andExpect(status().isTooManyRequests());

        asha = users.createAndLogIn();
        useUp(new RateLimit("feedback-day", 20, Duration.ofDays(1)));
        send(Map.of("kind", "IDEA", "message", "Hello")).andExpect(status().isTooManyRequests());

        assertThat(saved()).isEmpty();
    }

    // The job

    @Test
    void theJobDeletesMessagesAfterOneYear() throws Exception {
        send(Map.of("kind", "IDEA", "message", "Old"));
        jdbc.sql("UPDATE feedback SET created_at = now() - interval '366 days'").update();
        send(Map.of("kind", "IDEA", "message", "New"));

        cleanup.deleteOldMessages();

        assertThat(saved()).singleElement().satisfies(row -> assertThat(row).containsEntry("message", "New"));
    }

    @Test
    void theJobRunsAutomatically() {
        assertThat(scheduledTasks.getScheduledTasks())
                .anyMatch(task -> task.toString().contains("FeedbackCleanup.deleteOldMessages"));
    }

    // Helpers

    private ResultActions send(Map<String, Object> feedback) throws Exception {
        return mvc.perform(post("/api/v1/feedback")
                .with(asha)
                .header("User-Agent", CHROME_ON_WINDOWS)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(feedback)));
    }

    private List<Map<String, Object>> saved() {
        return jdbc.sql("SELECT * FROM feedback").query().listOfRows();
    }

    private void useUp(RateLimit limit) {
        while (rateLimiter.tryOnce(limit, asha.id().toString())) {
            // Until there are no tries left.
        }
    }
}
