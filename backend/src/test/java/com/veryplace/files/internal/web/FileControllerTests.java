package com.veryplace.files.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Uploads are in {@link FileUploadTests}. */
@Import({
    TestcontainersConfiguration.class,
    AccountTestConfiguration.class,
    FileStorageTestConfiguration.class,
    TestUsers.class
})
@SpringBootTest
@AutoConfigureMockMvc
class FileControllerTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    FakeFileStorage storage;

    @Autowired
    RateLimiter rateLimiter;

    TestUser asha;

    @BeforeEach
    void createUser() throws Exception {
        asha = users.createAndLogIn();
    }

    @AfterEach
    void repairTheStorage() {
        storage.reset();
    }

    // Show

    @Test
    void showsAnEmptyList() throws Exception {
        list(null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.nextCursor").value(Matchers.nullValue()));
    }

    @Test
    void showsTheNewestFileFirstAndTheRestOnTheNextPage() throws Exception {
        var ids = new ArrayList<String>();

        for (int i = 0; i < 21; i++) {
            ids.addFirst(upload("file-" + i + ".txt", "text/plain"));
        }

        String first = textOf(list(null));
        String cursor = JsonPath.read(first, "$.nextCursor");
        String second = textOf(list(cursor));

        assertThat(JsonPath.<List<String>>read(first, "$.items[*].id")).isEqualTo(ids.subList(0, 20));
        assertThat(JsonPath.<List<String>>read(second, "$.items[*].id")).containsExactly(ids.getLast());
        assertThat(JsonPath.<Object>read(second, "$.nextCursor")).isNull();
    }

    @Test
    void hasNoNextPageAfterExactlyOnePage() throws Exception {
        for (int i = 0; i < 20; i++) {
            upload("a.txt", "text/plain");
        }

        list(null)
                .andExpect(jsonPath("$.items.length()").value(20))
                .andExpect(jsonPath("$.nextCursor").value(Matchers.nullValue()));
    }

    @Test
    void refusesAWrongCursor() throws Exception {
        list("abc")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void showsOneFile() throws Exception {
        String id = upload("goa.jpg", "image/jpeg");

        mvc.perform(get("/api/v1/files/" + id).with(asha))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("goa.jpg"))
                .andExpect(jsonPath("$.contentType").value("image/jpeg"))
                .andExpect(jsonPath("$.sizeBytes").value(5));
    }

    /** Its content may not be there, so it would only give errors. */
    @Test
    void neverShowsAFileThatIsNotComplete() throws Exception {
        String id = upload("a.txt", "text/plain");
        jdbc.sql("UPDATE files SET uploaded_at = NULL WHERE id = ?")
                .param(UUID.fromString(id))
                .update();

        list(null).andExpect(jsonPath("$.items").isEmpty());
        assertGone(id);
    }

    // Download

    @Test
    void givesTheSameContentBack() throws Exception {
        String id = upload("goa.jpg", "image/jpeg");

        download(id)
                .andExpect(status().isOk())
                .andExpect(content().bytes("hello".getBytes(StandardCharsets.UTF_8)))
                .andExpect(header().string("Content-Type", "image/jpeg"))
                .andExpect(header().string("Content-Length", "5"));

        assertThat(storage.openStreams()).isZero();
    }

    /** The browser must save the file and never show it as a page of VeryPlace. No copy may stay in between. */
    @Test
    void aFileCannotRunOnOurWebsite() throws Exception {
        String id = upload("logo.svg", "image/svg+xml");

        download(id)
                .andExpect(header().string("Content-Disposition", Matchers.startsWith("attachment;")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Security-Policy", Matchers.containsString("default-src 'none'")))
                .andExpect(header().string("Cache-Control", Matchers.containsString("no-store")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"report.pdf", "Résumé & plan (1).pdf", "मेरी फ़ाइल.txt", "🌴.jpg", "a;b\"c'd%20.txt"})
    void keepsTheNameOfTheFile(String name) throws Exception {
        String sent =
                download(upload(name, "text/plain")).andReturn().getResponse().getHeader("Content-Disposition");

        assertThat(sent).isASCII().doesNotContain("\n", "\r");
        assertThat(ContentDisposition.parse(sent).getFilename()).isEqualTo(name);
    }

    /** A program can ask for only one type. The answer is still the file. */
    @Test
    void doesNotCareWhichTypeTheVisitorWants() throws Exception {
        String id = upload("goa.jpg", "image/jpeg");

        mvc.perform(get("/api/v1/files/" + id + "/content")
                        .with(asha)
                        .accept(MediaType.IMAGE_PNG, MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/jpeg"));
    }

    @Test
    void showsNoDetailsWhenTheStorageFails() throws Exception {
        String id = upload("a.txt", "text/plain");
        storage.breakDown();

        download(id)
                .andExpect(status().isInternalServerError())
                .andExpect(header().doesNotExist("Content-Disposition"))
                .andExpect(jsonPath("$.errorId").exists())
                .andExpect(content().string(Matchers.not(Matchers.containsString("Expected by the test"))));
    }

    @Test
    void saysThatFilesAreOff() throws Exception {
        String id = upload("a.txt", "text/plain");
        storage.switchOff();

        download(id)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FILES_OFF"));
    }

    @Test
    void stopsAUserWhoDownloadsTooOften() throws Exception {
        String id = upload("a.txt", "text/plain");
        var limit = new RateLimit("file-download", 300, Duration.ofHours(1));

        // Not with 300 real downloads. On a slow computer, they take so long that one more is allowed again.
        while (rateLimiter.tryOnce(limit, asha.id().toString())) {
            // Until nothing is left.
        }

        download(id)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }

    // Rename

    @Test
    void renamesAFile() throws Exception {
        String id = upload("a.txt", "text/plain");

        rename(id, "{\"name\": \"  Trip\\nto Goa.txt \"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Trip to Goa.txt"))
                .andExpect(jsonPath("$.sizeBytes").value(5));

        list(null).andExpect(jsonPath("$.items[0].name").value("Trip to Goa.txt"));
        download(id)
                .andExpect(content().string("hello"))
                .andExpect(header().string("Content-Disposition", Matchers.containsString("Trip")));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{}",
                "{\"name\": null}",
                "{\"name\": \" \"}",
                "{\"name\": \"\\u202E\"}",
                "{\"name\": \"a/b.txt\"}",
                "{\"name\": \"a\\\\b.txt\"}"
            })
    void refusesAWrongName(String body) throws Exception {
        String id = upload("a.txt", "text/plain");

        rename(id, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("name"));

        list(null).andExpect(jsonPath("$.items[0].name").value("a.txt"));
    }

    @Test
    void acceptsANameWithExactly255Characters() throws Exception {
        String id = upload("a.txt", "text/plain");

        rename(id, "{\"name\": \"%s\"}".formatted("a".repeat(255))).andExpect(status().isOk());
        rename(id, "{\"name\": \"%s\"}".formatted("a".repeat(256))).andExpect(status().isBadRequest());
    }

    // Delete

    @Test
    void aDeletedFileIsGoneForEveryone() throws Exception {
        String id = upload("a.txt", "text/plain");
        String other = upload("b.txt", "text/plain");

        remove(id).andExpect(status().isNoContent());

        assertGone(id);
        rename(id, "{\"name\": \"b.txt\"}").andExpect(status().isNotFound());
        remove(id).andExpect(status().isNotFound());
        list(null)
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(other));
    }

    /** So the owner can restore it later. */
    @Test
    void theTrashKeepsTheContent() throws Exception {
        String id = upload("a.txt", "text/plain");

        remove(id);

        assertThat(jdbc.sql("SELECT deleted_at IS NOT NULL FROM files WHERE id = ?")
                        .param(UUID.fromString(id))
                        .query(Boolean.class)
                        .single())
                .isTrue();
        assertThat(storage.contentOf(keyOf(id))).isNotNull();
    }

    /** Both requests read the file before the other one saves it. A new name must not bring the file back. */
    @Test
    void aNewNameNeverBringsADeletedFileBack() throws Exception {
        for (int i = 0; i < 20; i++) {
            String id = upload("a.txt", "text/plain");

            var renaming = CompletableFuture.runAsync(() -> run(() -> rename(id, "{\"name\": \"b.txt\"}")));
            var deleting = CompletableFuture.runAsync(() -> run(() -> remove(id)));
            CompletableFuture.allOf(renaming, deleting).join();

            assertGone(id);
        }
    }

    private void assertGone(String id) throws Exception {
        for (String path : List.of("", "/content")) {
            mvc.perform(get("/api/v1/files/" + id + path).with(asha))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("FILE_NOT_FOUND"));
        }
    }

    private String upload(String name, String contentType) throws Exception {
        var file = new MockMultipartFile("file", name, contentType, "hello".getBytes(StandardCharsets.UTF_8));
        var answer =
                mvc.perform(multipart("/api/v1/files").file(file).with(asha)).andExpect(status().isCreated());

        return JsonPath.read(textOf(answer), "$.id");
    }

    private ResultActions list(String cursor) throws Exception {
        var request = get("/api/v1/files").with(asha);

        return mvc.perform(cursor == null ? request : request.param("cursor", cursor));
    }

    private ResultActions download(String id) throws Exception {
        return mvc.perform(get("/api/v1/files/" + id + "/content").with(asha));
    }

    private ResultActions rename(String id, String body) throws Exception {
        return mvc.perform(patch("/api/v1/files/" + id)
                .with(asha)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions remove(String id) throws Exception {
        return mvc.perform(delete("/api/v1/files/" + id).with(asha));
    }

    private FileKey keyOf(String id) {
        return new FileKey(jdbc.sql("SELECT storage_key FROM files WHERE id = ?")
                .param(UUID.fromString(id))
                .query(String.class)
                .single());
    }

    private static String textOf(ResultActions answer) throws Exception {
        return answer.andReturn().getResponse().getContentAsString();
    }

    private static void run(Request request) {
        try {
            request.send();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private interface Request {

        void send() throws Exception;
    }
}
