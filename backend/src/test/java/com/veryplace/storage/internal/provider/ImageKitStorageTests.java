package com.veryplace.storage.internal.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.veryplace.TestcontainersConfiguration;
import com.veryplace.storage.FileKey;
import com.veryplace.storage.StorageException;
import com.veryplace.storage.UnsupportedContentException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Random;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.jdbc.core.simple.JdbcClient;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class ImageKitStorageTests {

    private final FileKey key = FileKey.create();
    private final FakeImageKit imageKit = new FakeImageKit();

    @Autowired
    JdbcClient jdbc;

    ImageKitStorage storage;

    @BeforeEach
    void connect() {
        storage = new ImageKitStorage(imageKit.settings(), new StoredFiles(jdbc));
    }

    @AfterEach
    void stop() {
        imageKit.stop();
    }

    // Save and open

    @Test
    void givesTheSameContentBack() throws Exception {
        byte[] content = new byte[300_000];
        new Random(7).nextBytes(content);

        storage.save(key, new ByteArrayResource(content));

        assertThat(storage.isOn()).isTrue();
        assertThat(read(key)).isEqualTo(content);
    }

    @Test
    void savesAPrivateFileInOurFolderUnderOurKey() {
        save("hello");

        assertThat(imageKit.file(key.value()).isPrivate()).isTrue();
        assertThat(imageKit.file(key.value()).content()).isEqualTo("hello".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void aSecondFileWithTheSameKeyReplacesTheFirst() throws Exception {
        save("first");
        save("second");

        assertThat(read(key)).asString().isEqualTo("second");

        storage.delete(key);

        assertThat(imageKit.file(key.value())).isNull();
    }

    /** The service can never show a web page again, so the user must hear it now and not at the download. */
    @ParameterizedTest
    @ValueSource(strings = {"text/html", "text/html; charset=utf-8", "TEXT/HTML"})
    void refusesAWebPage(String mime) {
        imageKit.recognizeEveryFileAs(mime);

        assertThatExceptionOfType(UnsupportedContentException.class).isThrownBy(() -> save("<!doctype html>"));
    }

    @Test
    void refusesAFileThatAnyoneCouldOpen() {
        imageKit.makeFilesPublic();

        assertFails("The file is not private in ImageKit", () -> save("hello"));
    }

    @Test
    void refusesAFileThatDidNotArriveAsAWhole() {
        imageKit.loseTheEndOfEveryFile();

        assertFails("ImageKit did not get the whole file", () -> save("hello"));
    }

    // Check the connection

    @Test
    void checksTheConnectionWithOneQuestion() {
        storage.checkConnection();

        assertThat(imageKit.requests()).containsExactly("GET /v1/files");
    }

    /** Somebody waits for the answer, so there is no second try. */
    @ParameterizedTest
    @ValueSource(ints = {401, 403, 429, 500})
    void aCheckFailsAtOnce(int status) {
        imageKit.failNext(1, status);

        assertFails("ImageKit refused to answer a check, status " + status, storage::checkConnection);
        assertThat(imageKit.requests()).hasSize(1);
    }

    // Delete

    @Test
    void deletesAFileForGood() {
        save("hello");

        storage.delete(key);

        assertThat(imageKit.file(key.value())).isNull();
        assertFails("ImageKit refused to open a file, status 404", () -> storage.open(key));
        assertThat(rowsOf(key)).isZero();
    }

    @Test
    void deletingTwiceIsFine() {
        save("hello");

        storage.delete(key);
        storage.delete(key);

        assertThat(rowsOf(key)).isZero();
    }

    @Test
    void deletingAFileThatIsAlreadyGoneInImageKitIsFine() {
        save("hello");
        imageKit.failNext(1, 404);

        storage.delete(key);

        assertThat(rowsOf(key)).isZero();
    }

    /** For example after a crash between the upload and our own note. */
    @Test
    void deletesAFileAlsoWhenWeForgotItsId() {
        save("hello");
        new StoredFiles(jdbc).forget(key);

        storage.delete(key);

        assertThat(imageKit.file(key.value())).isNull();
    }

    @Test
    void remembersTheFileWhenDeletingFails() {
        save("hello");
        imageKit.failNext(3, 500);

        assertFails("ImageKit refused to delete a file, status 500", () -> storage.delete(key));
        assertThat(rowsOf(key)).isEqualTo(1);
    }

    // Problems

    @ParameterizedTest
    @ValueSource(ints = {429, 500, 503})
    void triesAgainAfterAShortProblem(int status) throws Exception {
        imageKit.failNext(2, status);
        save("hello");

        imageKit.failNext(2, status);

        assertThat(read(key)).asString().isEqualTo("hello");
    }

    @Test
    void givesUpAfterThreeTries() {
        imageKit.failNext(10, 500);

        assertFails("ImageKit refused to save a file, status 500", () -> save("hello"));
        assertThat(imageKit.requests()).containsExactly("POST /upload", "POST /upload", "POST /upload");
    }

    /** A wrong key or a full storage does not go away by itself. */
    @ParameterizedTest
    @ValueSource(ints = {400, 401, 403})
    void doesNotTryAgainAfterARefusal(int status) {
        imageKit.failNext(1, status);

        assertFails("ImageKit refused to save a file, status " + status, () -> save("hello"));
        assertThat(imageKit.requests()).hasSize(1);
    }

    @Test
    void saysWhenImageKitDoesNotAnswer() {
        imageKit.stop();

        assertFails("ImageKit did not answer when we tried to save a file", () -> save("hello"));
        assertFails("ImageKit did not answer when we tried to open a file", () -> storage.open(key));
        assertFails("ImageKit did not answer when we tried to find a file", () -> storage.delete(key));
    }

    /** Somebody is waiting for the upload. After a long time without an answer, a second try would take too long. */
    @Test
    void doesNotTryAgainAfterALongWait() {
        imageKit.waitBeforeEveryAnswer(Duration.ofMillis(1500));

        assertFails("ImageKit did not answer when we tried to save a file", () -> save("hello"));
        assertThat(imageKit.requests()).hasSize(1);
    }

    private void save(String text) {
        storage.save(key, new ByteArrayResource(text.getBytes(StandardCharsets.UTF_8)));
    }

    private byte[] read(FileKey wanted) throws IOException {
        try (InputStream content = storage.open(wanted)) {
            return content.readAllBytes();
        }
    }

    private int rowsOf(FileKey wanted) {
        return jdbc.sql("SELECT count(*) FROM stored_files WHERE file_key = ?")
                .param(wanted.value())
                .query(Integer.class)
                .single();
    }

    /** Checks also that no address, key or secret can reach the logs. */
    private void assertFails(String reason, ThrowingCallable action) {
        assertThatExceptionOfType(StorageException.class)
                .isThrownBy(action)
                .withNoCause()
                .satisfies(problem -> {
                    assertThat(problem.getMessage()).startsWith(reason);
                    assertThat(List.of(key.value(), FakeImageKit.PRIVATE_KEY, "localhost"))
                            .noneMatch(problem.getMessage()::contains);
                });
    }
}
