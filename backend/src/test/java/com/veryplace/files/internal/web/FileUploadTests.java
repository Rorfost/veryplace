package com.veryplace.files.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.veryplace.TestcontainersConfiguration;
import com.veryplace.account.AccountTestConfiguration;
import com.veryplace.account.TestUser;
import com.veryplace.account.TestUsers;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.Sha256;
import com.veryplace.files.internal.scan.VirusScanner;
import com.veryplace.storage.FileKey;
import com.veryplace.storage.FileStorageTestConfiguration;
import com.veryplace.storage.FileStorageTestConfiguration.FakeFileStorage;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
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
class FileUploadTests {

    private static final String WEB_PAGE = "<!doctype html><title>Hi</title>";
    private static final int MB = 1024 * 1024;

    @Autowired
    MockMvc mvc;

    @Autowired
    TestUsers users;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    FakeFileStorage storage;

    /** Off, unless a test says something else. VirusScannerTests looks at the real one. */
    @MockitoBean
    VirusScanner scanner;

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

    // Upload

    @Test
    void savesTheFile() throws Exception {
        String answer = upload("Résumé.pdf", "application/pdf", "hello")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Résumé.pdf"))
                .andExpect(jsonPath("$.contentType").value("application/pdf"))
                .andExpect(jsonPath("$.sizeBytes").value(5))
                .andExpect(jsonPath("$.createdAt").exists())
                .andReturn()
                .getResponse()
                .getContentAsString();

        var row = jdbc.sql("SELECT * FROM files WHERE id = ?")
                .param(UUID.fromString(JsonPath.read(answer, "$.id")))
                .query()
                .singleRow();

        assertThat(row).containsEntry("account_id", asha.id()).containsEntry("sha256", Sha256.hash("hello"));
        assertThat(row.get("uploaded_at")).isNotNull();
        assertThat(row.get("deleted_at")).isNull();
        assertThat(storage.contentOf(new FileKey((String) row.get("storage_key"))))
                .isEqualTo("hello".getBytes(StandardCharsets.UTF_8));
    }

    // Viruses

    @Test
    void keepsNothingOfAVirus() throws Exception {
        when(scanner.isOn()).thenReturn(true);
        when(scanner.findsVirus(any())).thenReturn(true);
        int savedBefore = storage.size();

        upload("a.txt", "text/plain", "hello")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("HARMFUL_FILE"));

        assertThat(rows()).isZero();
        assertThat(storage.size()).isEqualTo(savedBefore);
    }

    @Test
    void acceptsAGoodFileWhileTheScannerIsOn() throws Exception {
        when(scanner.isOn()).thenReturn(true);

        upload("a.txt", "text/plain", "hello").andExpect(status().isCreated());

        verify(scanner).findsVirus(any());
    }

    /** The user can try again later. An unchecked file would be worse. */
    @Test
    void keepsNothingWhileTheScannerIsBroken() throws Exception {
        when(scanner.isOn()).thenReturn(true);
        when(scanner.findsVirus(any())).thenThrow(new IllegalStateException("ClamAV did not answer"));

        upload("a.txt", "text/plain", "hello")
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(Matchers.not(Matchers.containsString("ClamAV"))));

        assertThat(rows()).isZero();
    }

    /** The key opens the file in the storage, so nobody outside may see it. */
    @Test
    void neverShowsTheKeyOfTheStorage() throws Exception {
        String answer =
                upload("a.txt", "text/plain", "hello").andReturn().getResponse().getContentAsString();

        assertThat(answer).doesNotContain(keyOfTheOnlyFile()).doesNotContain("Key", "sha256");
    }

    @Test
    void acceptsTheSameFileTwice() throws Exception {
        upload("a.txt", "text/plain", "hello").andExpect(status().isCreated());
        upload("a.txt", "text/plain", "hello").andExpect(status().isCreated());

        assertThat(rows()).isEqualTo(2);
    }

    /** The browser can send anything here. */
    @ParameterizedTest
    @CsvSource(
            nullValues = "none",
            value = {
                "image/PNG, image/png",
                "text/plain; charset=utf-8, text/plain",
                "none, application/octet-stream",
                "'', application/octet-stream",
                "nonsense, application/octet-stream",
                "*/*, application/octet-stream",
                "image/*, application/octet-stream"
            })
    void savesOnlyARealContentType(String sent, String saved) throws Exception {
        upload("a", sent, "hello")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contentType").value(saved));
    }

    @Test
    void savesOnlyAShortContentType() throws Exception {
        upload("a", "text/" + "x".repeat(300), "hello")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contentType").value("application/octet-stream"));
    }

    // What we refuse

    @Test
    void refusesAnEmptyFile() throws Exception {
        upload("a.txt", "text/plain", "")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("FILE_EMPTY"));

        assertThat(rows()).isZero();
    }

    @Test
    void refusesAFormWithoutAFile() throws Exception {
        mvc.perform(multipart("/api/v1/files").with(asha))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void refusesAWebPageAndKeepsNothingOfIt() throws Exception {
        int filesBefore = storage.size();

        upload("page.html", "text/html", WEB_PAGE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WEB_PAGE_NOT_ALLOWED"))
                .andExpect(jsonPath("$.detail").value(Matchers.containsString("ZIP")));

        assertThat(rows()).isZero();
        assertThat(storage.size()).isEqualTo(filesBefore);
    }

    /** The row still knows the key, so the file can be deleted later. */
    @Test
    void remembersAWebPageThatCouldNotBeDeleted() throws Exception {
        storage.refuseToDelete();

        upload("page.html", "text/html", WEB_PAGE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("WEB_PAGE_NOT_ALLOWED"));

        assertThat(rows()).isEqualTo(1);
        assertThat(readyRows()).isZero();
    }

    @Test
    void refusesEverythingWhileNoStorageIsConnected() throws Exception {
        storage.switchOff();

        upload("a.txt", "text/plain", "hello")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FILES_OFF"));

        assertThat(rows()).isZero();
    }

    /** The file may still arrive after our error, so the row must keep the key. */
    @Test
    void showsNoDetailsWhenTheStorageFails() throws Exception {
        storage.breakDown();

        upload("a.txt", "text/plain", "hello")
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.errorId").exists())
                .andExpect(content().string(Matchers.not(Matchers.containsString("Expected by the test"))));

        assertThat(rows()).isEqualTo(1);
        assertThat(readyRows()).isZero();
    }

    // Limits

    @Test
    void allows500MbInOneDay() throws Exception {
        for (int i = 0; i < 24; i++) {
            insertFile(asha.id(), 20 * MB, "1 hour", true);
        }

        insertFile(asha.id(), 20 * MB - 5, "23 hours", true);

        upload("a.txt", "text/plain", "hello").andExpect(status().isCreated());
        upload("a.txt", "text/plain", "!")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("UPLOAD_LIMIT_REACHED"));
    }

    @Test
    void doesNotCountOldFilesFailedUploadsAndOtherUsers() throws Exception {
        for (int i = 0; i < 25; i++) {
            insertFile(asha.id(), 20 * MB, "25 hours", true);
            insertFile(asha.id(), 20 * MB, "11 minutes", false);
            insertFile(UUID.randomUUID(), 20 * MB, "1 minute", true);
        }

        upload("a.txt", "text/plain", "hello").andExpect(status().isCreated());
    }

    /** Otherwise a user could upload and delete the whole day. */
    @Test
    void countsDeletedFilesAndUploadsOnTheirWay() throws Exception {
        for (int i = 0; i < 24; i++) {
            insertFile(asha.id(), 20 * MB, "1 hour", true);
        }

        insertFile(asha.id(), 20 * MB, "1 minute", false);
        jdbc.sql("UPDATE files SET deleted_at = now() WHERE account_id = ? AND uploaded_at IS NOT NULL")
                .param(asha.id())
                .update();

        upload("a.txt", "text/plain", "hello").andExpect(status().isTooManyRequests());
    }

    @Test
    void twoUploadsAtTheSameMomentCannotPassTheLimitTogether() throws Exception {
        for (int i = 0; i < 24; i++) {
            insertFile(asha.id(), 20 * MB, "1 hour", true);
        }

        // Now 5 bytes are left, and every upload has 5.
        insertFile(asha.id(), 20 * MB - 5, "1 hour", true);

        var answers =
                IntStream.range(0, 6)
                        .mapToObj(_ -> CompletableFuture.supplyAsync(this::statusOfASmallUpload))
                        .toList()
                        .stream()
                        .map(CompletableFuture::join)
                        .toList();

        assertThat(answers)
                .containsOnlyOnce(201)
                .filteredOn(status -> status != 201)
                .containsOnly(429);
    }

    @Test
    void stopsAUserWhoTriesTooOften() throws Exception {
        var limit = new RateLimit("file-upload", 300, Duration.ofHours(1));

        // Not with 300 real uploads. On a slow computer, they take so long that one more is allowed again.
        while (rateLimiter.tryOnce(limit, asha.id().toString())) {
            // Until nothing is left.
        }

        upload("a.txt", "text/plain", "hello")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }

    private int statusOfASmallUpload() {
        try {
            return upload("a.txt", "text/plain", "hello")
                    .andReturn()
                    .getResponse()
                    .getStatus();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private ResultActions upload(String name, String contentType, String text) throws Exception {
        var file = new MockMultipartFile("file", name, contentType, text.getBytes(StandardCharsets.UTF_8));

        return mvc.perform(multipart("/api/v1/files").file(file).with(asha));
    }

    private void insertFile(UUID ownerId, long size, String age, boolean isReady) {
        jdbc.sql("""
                        INSERT INTO files
                            (account_id, storage_key, name, content_type, size_bytes, sha256, created_at, uploaded_at)
                        VALUES (?, ?, 'old', 'text/plain', ?, sha256('old'), now() - ?::interval, ?)
                        """)
                .params(
                        ownerId,
                        FileKey.create().value(),
                        size,
                        age,
                        isReady ? new java.sql.Timestamp(System.currentTimeMillis()) : null)
                .update();
    }

    private String keyOfTheOnlyFile() {
        return jdbc.sql("SELECT storage_key FROM files WHERE account_id = ?")
                .param(asha.id())
                .query(String.class)
                .single();
    }

    private int rows() {
        return count("SELECT count(*) FROM files WHERE account_id = ?");
    }

    private int readyRows() {
        return count("SELECT count(*) FROM files WHERE account_id = ? AND uploaded_at IS NOT NULL");
    }

    private int count(String sql) {
        return jdbc.sql(sql).param(asha.id()).query(Integer.class).single();
    }
}
