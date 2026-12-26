package com.veryplace.account.internal.photo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.storage.FileKey;
import com.veryplace.storage.FileStorageTestConfiguration;
import com.veryplace.storage.FileStorageTestConfiguration.FakeFileStorage;
import java.awt.Color;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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

@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class
})
@SpringBootTest
@AutoConfigureMockMvc
class PhotoControllerTests {

    private static final byte[] BLUE = TestPictures.draw("png", 1024, 1024, Color.BLUE);
    private static final byte[] RED = TestPictures.draw("jpeg", 1024, 1024, Color.RED);

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    FakeFileStorage storage;

    @Autowired
    PhotoService photos;

    @Autowired
    PhotoCleanup cleanup;

    @Autowired
    RateLimiter rateLimiter;

    @Autowired
    ScheduledTaskHolder scheduledTasks;

    TestUser asha;

    @BeforeEach
    void startEmpty() throws Exception {
        jdbc.sql("UPDATE accounts SET photo_id = NULL").update();
        jdbc.sql("DELETE FROM account_photos").update();

        asha = users.createAndLogIn();
    }

    @AfterEach
    void repairTheStorage() {
        storage.reset();
    }

    // Save and look

    @Test
    void savesAPhoto() throws Exception {
        String url = JsonPath.read(
                save(BLUE)
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.url", matchesPattern("/api/v1/profile-photos/[0-9a-f-]{36}")))
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.url");

        me().andExpect(jsonPath("$.photoUrl").value(url))
                .andExpect(jsonPath("$.photosEnabled").value(true))
                .andExpect(jsonPath("$.hasGooglePhoto").value(false));

        // Never the file of the user, only our own small picture.
        byte[] shown = open(url)
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        assertThat(TestPictures.read(shown).getWidth()).isEqualTo(512);
        assertThat(storage.openStreams()).isZero();
    }

    @Test
    void onlyThisBrowserMayKeepAPhoto() throws Exception {
        String url = urlOf(save(BLUE));

        open(url)
                .andExpect(header().string("Cache-Control", containsString("private")))
                .andExpect(header().string("Cache-Control", containsString("max-age=31536000")))
                .andExpect(header().string("Cache-Control", containsString("immutable")));
    }

    @Test
    void aNewPhotoHasANewAddressAndTheOldOneStops() throws Exception {
        String old = urlOf(save(BLUE));
        String current = urlOf(save(RED));

        assertThat(current).isNotEqualTo(old);
        me().andExpect(jsonPath("$.photoUrl").value(current));
        open(current).andExpect(status().isOk());
        assertNotFound(open(old));
    }

    @Test
    void removesThePhoto() throws Exception {
        String url = urlOf(save(BLUE));

        remove().andExpect(status().isNoContent());

        me().andExpect(jsonPath("$.photoUrl", nullValue()));
        assertNotFound(open(url));
        remove().andExpect(status().isNoContent());
    }

    @Test
    void nobodyElseCanSeeThePhoto() throws Exception {
        String url = urlOf(save(BLUE));
        TestUser ravi = users.createAndLogIn();

        assertNotFound(mvc.perform(get(url).with(ravi)));
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
    }

    // Wrong files and problems

    /** A browser keeps a photo for one year, so it must never get only a half. */
    @Test
    void neverSendsHalfAPhoto() throws Exception {
        String url = urlOf(save(BLUE));
        storage.breakEveryDownloadInTheMiddle();

        open(url)
                .andExpect(status().isInternalServerError())
                .andExpect(header().string("Cache-Control", containsString("no-store")));
        assertThat(storage.openStreams()).isZero();
    }

    @Test
    void refusesAFileThatIsNoPictureAndKeepsTheOldPhoto() throws Exception {
        String url = urlOf(save(BLUE));

        save("not a picture".getBytes())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PHOTO"));

        me().andExpect(jsonPath("$.photoUrl").value(url));
        assertThat(savedKeys()).hasSize(1);
    }

    @Test
    void keepsTheOldPhotoWhenTheStorageDoesNotAnswer() throws Exception {
        String url = urlOf(save(BLUE));

        storage.breakDown();
        save(RED).andExpect(status().isInternalServerError());

        storage.reset();
        me().andExpect(jsonPath("$.photoUrl").value(url));
        open(url).andExpect(status().isOk());

        // The new one may still arrive in the storage, so we must know its key.
        assertThat(savedKeys()).hasSize(2);
    }

    @Test
    void withoutAStorageServiceNobodyHasAPhoto() throws Exception {
        String url = urlOf(save(BLUE));

        storage.switchOff();

        me().andExpect(jsonPath("$.photoUrl", nullValue()))
                .andExpect(jsonPath("$.photosEnabled").value(false));
        for (ResultActions answer : List.of(save(RED), open(url), openGooglePhoto())) {
            answer.andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("PHOTOS_OFF"));
        }
    }

    @Test
    void withoutALoginWithGoogleThereIsNoGooglePhoto() throws Exception {
        openGooglePhoto()
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("GOOGLE_PHOTO_NOT_FOUND"));
    }

    @Test
    void oneUserCanChangeThePhoto20TimesInOneHour() throws Exception {
        useUp(new RateLimit("photo-change", 20, Duration.ofHours(1)));

        save(BLUE).andExpect(status().isTooManyRequests());
        // Taking a photo away must always work.
        remove().andExpect(status().isNoContent());
    }

    // The job

    @Test
    void theJobDeletesOldPhotosAndKeepsTheCurrentOne() throws Exception {
        save(BLUE);
        FileKey old = savedKeys().getFirst();
        String url = urlOf(save(RED));
        makeOlder("61 minutes");

        cleanup.deleteUnused();

        assertThat(storage.contentOf(old)).isNull();
        assertThat(savedKeys()).hasSize(1).doesNotContain(old);
        open(url).andExpect(status().isOk());
    }

    @Test
    void theJobLeavesAPhotoAloneThatIsOnItsWay() throws Exception {
        save(BLUE);
        remove();
        makeOlder("59 minutes");

        cleanup.deleteUnused();

        assertThat(savedKeys()).hasSize(1);
    }

    @Test
    void theJobTriesAgainWhenTheStorageDoesNotAnswer() throws Exception {
        save(BLUE);
        remove();
        makeOlder("2 hours");

        storage.breakDown();
        cleanup.deleteUnused();
        assertThat(savedKeys()).hasSize(1);

        storage.reset();
        jdbc.sql("UPDATE job_tries SET next_try_at = now()").update();
        cleanup.deleteUnused();
        assertThat(savedKeys()).isEmpty();
    }

    /** The owner can restore the account for 30 days. */
    @Test
    void aDeletedAccountKeepsItsPhotoUntilTheAccountIsRemoved() throws Exception {
        String url = urlOf(save(BLUE));
        makeOlder("29 days");
        jdbc.sql("UPDATE accounts SET deleted_at = now() WHERE id = ?")
                .param(asha.id())
                .update();

        cleanup.deleteUnused();
        assertThat(savedKeys()).hasSize(1);
        assertNotFound(open(url));

        jdbc.sql("DELETE FROM accounts WHERE id = ?").param(asha.id()).update();
        cleanup.deleteUnused();
        assertThat(savedKeys()).isEmpty();
    }

    @Test
    void runsAutomatically() {
        assertThat(scheduledTasks.getScheduledTasks())
                .anyMatch(task -> task.toString().contains("PhotoCleanup.deleteUnused"));
    }

    // Space

    @Test
    void countsEveryPhotoThatIsInTheStorage() throws Exception {
        assertThat(photos.countBytes()).isZero();

        save(BLUE);
        save(RED);

        assertThat(photos.countBytes())
                .isEqualTo(savedKeys().stream()
                        .mapToLong(key -> storage.contentOf(key).length)
                        .sum())
                .isPositive();
    }

    // Helpers

    private ResultActions save(byte[] picture) throws Exception {
        // The browser can say anything about a file.
        return mvc.perform(multipart("/api/v1/accounts/me/photo")
                .file(new MockMultipartFile("file", "me.txt", "text/plain", picture))
                .with(asha));
    }

    private ResultActions remove() throws Exception {
        return mvc.perform(delete("/api/v1/accounts/me/photo").with(asha));
    }

    private ResultActions me() throws Exception {
        return mvc.perform(get("/api/v1/accounts/me").with(asha)).andExpect(status().isOk());
    }

    private ResultActions open(String url) throws Exception {
        return mvc.perform(get(url).with(asha));
    }

    private ResultActions openGooglePhoto() throws Exception {
        return open("/api/v1/accounts/me/google-photo");
    }

    private static String urlOf(ResultActions saved) throws Exception {
        return JsonPath.read(saved.andReturn().getResponse().getContentAsString(), "$.url");
    }

    private static void assertNotFound(ResultActions answer) throws Exception {
        answer.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("PHOTO_NOT_FOUND"));
    }

    /** The oldest first. */
    private List<FileKey> savedKeys() {
        return jdbc
                .sql("SELECT storage_key FROM account_photos ORDER BY created_at")
                .query(String.class)
                .list()
                .stream()
                .map(FileKey::new)
                .toList();
    }

    private void makeOlder(String time) {
        jdbc.sql("UPDATE account_photos SET created_at = created_at - CAST(? AS INTERVAL)")
                .param(time)
                .update();
    }

    private void useUp(RateLimit limit) {
        while (rateLimiter.tryOnce(limit, asha.id().toString())) {
            // Until there are no tries left.
        }
    }
}
