package com.veryplace.feedback.internal.screenshots;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.TestPictures;
import com.veryplace.storage.FileKey;
import com.veryplace.storage.FileStorageTestConfiguration;
import com.veryplace.storage.FileStorageTestConfiguration.FakeFileStorage;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** {@link com.veryplace.ownership.OwnershipTests} checks that nobody can add a picture to the message of another user. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class
})
@SpringBootTest
@AutoConfigureMockMvc
class ScreenshotControllerTests {

    private static final byte[] BLUE = TestPictures.draw("png", 800, 600, Color.BLUE);
    private static final byte[] RED = TestPictures.draw("jpeg", 800, 600, Color.RED);

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    FakeFileStorage storage;

    @Autowired
    ScreenshotService screenshots;

    @Autowired
    ScreenshotCleanup cleanup;

    @Autowired
    RateLimiter rateLimiter;

    @Autowired
    ScheduledTaskHolder scheduledTasks;

    TestUser asha;
    String feedbackId;

    @BeforeEach
    void startWithOneMessage() throws Exception {
        jdbc.sql("DELETE FROM feedback").update();
        jdbc.sql("DELETE FROM feedback_screenshots").update();

        asha = users.createAndLogIn();
        feedbackId = sendMessage();
    }

    @AfterEach
    void repairTheStorage() {
        storage.reset();
    }

    // Add

    @ParameterizedTest
    @CsvSource({"png, 2560, 1600", "jpeg, 390, 844", "png, 512, 8192"})
    void savesTheWholePicture(String format, int width, int height) throws Exception {
        add(TestPictures.draw(format, width, height, Color.BLUE)).andExpect(status().isCreated());

        BufferedImage saved = TestPictures.read(storage.contentOf(currentKey()));
        assertThat(saved.getWidth()).isEqualTo(width);
        assertThat(saved.getHeight()).isEqualTo(height);
        TestPictures.assertLooksLike(saved, width / 2, height / 2, Color.BLUE);
    }

    /** Only our own copy, because the file can hold more than the picture. */
    @Test
    void neverKeepsTheFileOfTheUser() throws Exception {
        add(BLUE).andExpect(status().isCreated());

        assertThat(storage.contentOf(currentKey())).isNotEqualTo(BLUE).startsWith(0xFF, 0xD8, 0xFF);
    }

    @Test
    void aSecondPictureTakesThePlaceOfTheFirst() throws Exception {
        add(BLUE);
        add(RED).andExpect(status().isCreated());

        TestPictures.assertLooksLike(TestPictures.read(storage.contentOf(currentKey())), 400, 300, Color.RED);
    }

    // Wrong files and problems

    @Test
    void refusesAFileThatIsNoPicture() throws Exception {
        add("not a picture".getBytes())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_SCREENSHOT"));

        assertThat(savedKeys()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"2049, 2048", "10, 8193"})
    void refusesAPictureThatIsTooLarge(int width, int height) throws Exception {
        add(TestPictures.draw("png", width, height, Color.BLUE))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_SCREENSHOT"));
    }

    @Test
    void onlyAMessageOfTheLastHourCanGetAPicture() throws Exception {
        makeOlder("feedback", "59 minutes");
        add(BLUE).andExpect(status().isCreated());

        makeOlder("feedback", "2 minutes");
        add(RED).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("FEEDBACK_NOT_FOUND"));
        assertThat(savedKeys()).hasSize(1);
    }

    @Test
    void theMessageStaysWhenTheStorageDoesNotAnswer() throws Exception {
        storage.breakDown();
        add(BLUE).andExpect(status().isInternalServerError());

        assertThat(messages()).isEqualTo(1);
        assertThat(currentScreenshot()).isNull();
        // It may still arrive in the storage, so we must know its key.
        assertThat(savedKeys()).hasSize(1);

        storage.reset();
        add(BLUE).andExpect(status().isCreated());
        assertThat(currentScreenshot()).isNotNull();
    }

    @Test
    void withoutAStorageServiceOnlyTheTextArrives() throws Exception {
        storage.switchOff();

        add(BLUE).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("SCREENSHOTS_OFF"));
        assertThat(messages()).isEqualTo(1);
    }

    @Test
    void oneUserCanSend10PicturesInOneHour() throws Exception {
        RateLimit limit = new RateLimit("feedback-screenshot", 10, Duration.ofHours(1));
        while (rateLimiter.tryOnce(limit, asha.id().toString())) {
            // Until there are no tries left.
        }

        add(BLUE).andExpect(status().isTooManyRequests());
    }

    // The job

    @Test
    void theJobDeletesPicturesAfter90DaysAndKeepsTheMessage() throws Exception {
        add(BLUE);
        FileKey key = currentKey();

        makeOlder("feedback_screenshots", "89 days");
        cleanup.deleteOld();
        assertThat(storage.contentOf(key)).isNotNull();

        makeOlder("feedback_screenshots", "2 days");
        cleanup.deleteOld();
        assertThat(storage.contentOf(key)).isNull();
        assertThat(savedKeys()).isEmpty();
        assertThat(currentScreenshot()).isNull();
        assertThat(messages()).isEqualTo(1);
    }

    @Test
    void theJobDeletesPicturesThatNoMessageUses() throws Exception {
        add(BLUE);
        FileKey first = currentKey();
        add(RED);
        FileKey second = currentKey();

        // The picture may still be on its way.
        makeOlder("feedback_screenshots", "59 minutes");
        cleanup.deleteOld();
        assertThat(savedKeys()).containsExactly(first, second);

        makeOlder("feedback_screenshots", "2 minutes");
        cleanup.deleteOld();
        assertThat(savedKeys()).containsExactly(second);
        assertThat(storage.contentOf(first)).isNull();

        // The same happens when the message is too old, or when its account is gone.
        jdbc.sql("DELETE FROM feedback").update();
        cleanup.deleteOld();
        assertThat(savedKeys()).isEmpty();
        assertThat(storage.contentOf(second)).isNull();
    }

    @Test
    void theJobTriesAgainWhenTheStorageDoesNotAnswer() throws Exception {
        add(BLUE);
        makeOlder("feedback_screenshots", "91 days");

        storage.breakDown();
        cleanup.deleteOld();
        assertThat(savedKeys()).hasSize(1);

        storage.reset();
        jdbc.sql("UPDATE job_tries SET next_try_at = now()").update();
        cleanup.deleteOld();
        assertThat(savedKeys()).isEmpty();
    }

    @Test
    void theJobRunsAutomatically() {
        assertThat(scheduledTasks.getScheduledTasks())
                .anyMatch(task -> task.toString().contains("ScreenshotCleanup.deleteOld"));
    }

    // Space

    @Test
    void countsForTheSpaceOfTheWholeApp() throws Exception {
        assertThat(screenshots.countBytes()).isZero();

        add(BLUE);

        assertThat(screenshots.countBytes()).isEqualTo(storage.contentOf(currentKey()).length);
    }

    // Helpers

    private String sendMessage() throws Exception {
        String answer = mvc.perform(post("/api/v1/feedback")
                        .with(asha)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"kind": "PROBLEM", "message": "The list is empty."}
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(answer, "$.id");
    }

    private ResultActions add(byte[] picture) throws Exception {
        // The browser can say anything about a file.
        return mvc.perform(multipart("/api/v1/feedback/{feedbackId}/screenshot", feedbackId)
                .file(new MockMultipartFile("file", "page.txt", "text/plain", picture))
                .with(asha));
    }

    private int messages() {
        return jdbc.sql("SELECT count(*) FROM feedback").query(Integer.class).single();
    }

    private UUID currentScreenshot() {
        return (UUID) jdbc.sql("SELECT screenshot_id FROM feedback")
                .query()
                .singleRow()
                .get("screenshot_id");
    }

    private FileKey currentKey() {
        return new FileKey(jdbc.sql("""
                        SELECT s.storage_key FROM feedback_screenshots s JOIN feedback f ON f.screenshot_id = s.id
                        """).query(String.class).single());
    }

    /** The oldest first. */
    private List<FileKey> savedKeys() {
        return jdbc
                .sql("SELECT storage_key FROM feedback_screenshots ORDER BY created_at")
                .query(String.class)
                .list()
                .stream()
                .map(FileKey::new)
                .toList();
    }

    private void makeOlder(String table, String time) {
        jdbc.sql("UPDATE " + table + " SET created_at = created_at - CAST(? AS INTERVAL)")
                .param(time)
                .update();
    }
}
