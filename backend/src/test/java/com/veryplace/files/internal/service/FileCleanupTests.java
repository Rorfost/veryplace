package com.veryplace.files.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import com.veryplace.AppTest;
import com.veryplace.account.TestUsers;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharingService;
import com.veryplace.storage.FileKey;
import com.veryplace.storage.FileStorageTestConfiguration.FakeFileStorage;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionTemplate;

/** The jobs that delete files for good. */
@AppTest
class FileCleanupTests {

    private static final AccessRules NO_RULES = new AccessRules(null, null, null);

    @Autowired
    FileCleanup cleanup;

    @Autowired
    UploadService uploads;

    @Autowired
    FileService files;

    @Autowired
    FileTrash trash;

    @Autowired
    FileCopies copies;

    @Autowired
    FileRepository repository;

    @Autowired
    FileShareService shares;

    @Autowired
    SharingService sharing;

    @Autowired
    TestUsers users;

    @Autowired
    FakeFileStorage storage;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    TransactionTemplate transaction;

    /** Different in each test, because a blocked file blocks all copies. */
    private final String content = "photo " + UUID.randomUUID();

    private UUID asha;
    private UUID mia;

    @BeforeEach
    void createAUser() throws Exception {
        asha = users.createAndLogIn().id();
        mia = users.createAndLogIn().id();
    }

    @AfterEach
    void repairTheStorage() {
        storage.reset();
    }

    // The trash

    @Test
    void deletesAFileWithItsLinkAfter30Days() {
        UUID file = upload(asha);
        FileKey key = keyOf(file);
        UUID link = share(file);
        moveToTrash(file, "30 days 1 minute");

        cleanup.deleteOldFiles();

        assertThat(exists(file)).isFalse();
        assertThat(storage.contentOf(key)).isNull();
        assertThat(linkExists(link)).isFalse();
        assertThat(files.findUsage(asha).usedBytes()).isZero();
    }

    @Test
    void keepsAFileUntilItsLastDayIsOver() {
        UUID file = upload(asha);
        UUID link = share(file);
        moveToTrash(file, "29 days 23 hours");

        cleanup.deleteOldFiles();

        assertThat(exists(file)).isTrue();
        assertThat(storage.contentOf(keyOf(file))).isNotNull();
        assertThat(linkExists(link)).isTrue();
    }

    @Test
    void neverTouchesAFileThatIsNotInTheTrash() {
        UUID file = upload(asha);
        jdbc.sql("UPDATE files SET created_at = now() - INTERVAL '3 years', uploaded_at = now() - INTERVAL '3 years'"
                        + " WHERE id = ?")
                .param(file)
                .update();

        cleanup.deleteOldFiles();
        cleanup.deleteFailedUploads();

        assertThat(exists(file)).isTrue();
        assertThat(storage.contentOf(keyOf(file))).isNotNull();
    }

    @Test
    void keepsAFileThatTheOwnerTakesOutAtTheLastMoment() {
        UUID file = upload(asha);
        moveToTrash(file, "31 days");

        // The owner was faster, but the change is not complete when the job starts.
        CompletableFuture<Void> job = transaction.execute(_ -> {
            jdbc.sql("UPDATE files SET deleted_at = NULL WHERE id = ?")
                    .param(file)
                    .update();

            CompletableFuture<Void> started = CompletableFuture.runAsync(cleanup::deleteOldFiles);
            await().until(this::someoneWaits);

            return started;
        });
        job.join();

        assertThat(exists(file)).isTrue();
        assertThat(storage.contentOf(keyOf(file))).isNotNull();
    }

    @Test
    void theContentStaysUntilTheLastCopyIsGone() {
        UUID original = upload(asha);
        FileKey key = keyOf(original);
        UUID copy = copies.save(asha, List.of(original), mia).get(original);
        assertThat(keyOf(copy)).isEqualTo(key);

        moveToTrash(original, "31 days");
        cleanup.deleteOldFiles();

        assertThat(exists(original)).isFalse();
        assertThat(storage.contentOf(key)).isNotNull();

        files.moveToTrash(mia, copy);
        jdbc.sql("UPDATE files SET deleted_at = now() - INTERVAL '31 days' WHERE id = ?")
                .param(copy)
                .update();
        cleanup.deleteOldFiles();

        assertThat(exists(copy)).isFalse();
        assertThat(storage.contentOf(key)).isNull();
    }

    /** Asha deletes her file forever in the same moment. */
    @Test
    void theContentStaysForACopyThatSomebodySavesRightNow() {
        UUID original = upload(asha);

        CompletableFuture<Void> job = transaction.execute(_ -> {
            copies.save(asha, List.of(original), mia);

            CompletableFuture<Void> started = CompletableFuture.runAsync(() -> {
                moveToTrash(original, "31 days");
                cleanup.deleteOldFiles();
            });
            await().until(this::someoneWaits);

            return started;
        });
        FileKey key = keyOf(original);
        job.join();

        assertThat(exists(original)).isFalse();
        assertThat(storage.contentOf(key)).isNotNull();
    }

    @Test
    void triesAgainLaterWhenTheStorageDoesNotAnswer() {
        UUID file = upload(asha);
        FileKey key = keyOf(file);
        UUID link = share(file);
        moveToTrash(file, "31 days");

        storage.breakDown();
        cleanup.deleteOldFiles();

        // Only the row knows where the content is, so it must stay.
        assertThat(exists(file)).isTrue();
        assertThat(linkExists(link)).isTrue();

        storage.reset();
        cleanup.deleteOldFiles();
        assertThat(exists(file)).isTrue();

        endTheWaitOf(file);
        cleanup.deleteOldFiles();
        assertThat(exists(file)).isFalse();
        assertThat(storage.contentOf(key)).isNull();
    }

    // Deleted forever

    @Test
    void deletesAFileThatItsOwnerDeletedForever() {
        UUID file = upload(asha);
        FileKey key = keyOf(file);
        UUID link = share(file);
        files.moveToTrash(asha, file);

        assertThat(trash.deleteForever(asha, file)).isTrue();
        cleanup.deleteOldFiles();

        assertThat(exists(file)).isFalse();
        assertThat(storage.contentOf(key)).isNull();
        assertThat(linkExists(link)).isFalse();
    }

    /** Otherwise somebody could upload and delete the whole day. */
    @Test
    void anUploadCountsForOneDayAfterItsFileIsGone() {
        UUID old = upload(asha);
        UUID file = upload(asha);
        jdbc.sql("UPDATE files SET created_at = now() - INTERVAL '25 hours' WHERE id = ?")
                .param(old)
                .update();
        files.moveToTrash(asha, old);
        files.moveToTrash(asha, file);
        trash.empty(asha);

        cleanup.deleteOldFiles();
        assertThat(exists(file)).isFalse();
        assertThat(countUploadsOfToday()).isEqualTo(content.length());

        jdbc.sql("UPDATE deleted_uploads SET created_at = now() - INTERVAL '25 hours' WHERE account_id = ?")
                .param(asha)
                .update();
        cleanup.deleteOldFiles();
        assertThat(countUploadsOfToday()).isZero();
        assertThat(count("SELECT count(*) FROM deleted_uploads WHERE account_id = ?", asha))
                .isZero();
    }

    // Blocked by VeryPlace

    @Test
    void aBlockedFileStaysBlockedAfterTheTrash() throws Exception {
        UUID file = upload(asha);
        UUID link = share(file);
        sharing.block(link, BlockReason.HARMFUL);

        files.moveToTrash(asha, file);
        files.restore(asha, file);
        assertThat(sharing.isAnyBlocked(List.of(link))).isTrue();

        files.moveToTrash(asha, file);
        trash.deleteForever(asha, file);
        cleanup.deleteOldFiles();

        UUID copy = upload(asha);
        assertThatThrownBy(() -> shares.share(asha, copy, null, NO_RULES)).isInstanceOf(FileBlockedException.class);
    }

    @Test
    void aBlockedFileLeavesTheStorageButCannotComeBack() throws Exception {
        UUID file = upload(asha);
        FileKey key = keyOf(file);
        UUID link = share(file);
        sharing.block(link, BlockReason.HARMFUL);
        moveToTrash(file, "31 days");

        cleanup.deleteOldFiles();

        assertThat(exists(file)).isFalse();
        assertThat(storage.contentOf(key)).isNull();
        assertThat(sharing.isAnyBlocked(List.of(link))).isTrue();

        // Another account with the same content.
        UUID ravi = users.createAndLogIn().id();
        UUID copy = upload(ravi);
        assertThatThrownBy(() -> shares.share(ravi, copy, null, NO_RULES)).isInstanceOf(FileBlockedException.class);

        // The block was a mistake.
        sharing.unblock(link);
        assertThat(shares.share(ravi, copy, null, NO_RULES)).isNotNull();
    }

    // Uploads that broke off

    @Test
    void deletesAnUploadThatNeverArrived() {
        UUID file = upload(asha);
        FileKey key = keyOf(file);
        breakOff(file, "61 minutes");

        cleanup.deleteFailedUploads();

        assertThat(exists(file)).isFalse();
        assertThat(storage.contentOf(key)).isNull();
    }

    @Test
    void leavesAnUploadAloneThatMayStillRun() {
        UUID file = upload(asha);
        breakOff(file, "59 minutes");

        cleanup.deleteFailedUploads();

        assertThat(exists(file)).isTrue();
        assertThat(storage.contentOf(keyOf(file))).isNotNull();
    }

    @Test
    void remembersAFailedUploadUntilItsContentIsGone() {
        UUID file = upload(asha);
        breakOff(file, "2 hours");

        storage.refuseToDelete();
        cleanup.deleteFailedUploads();

        assertThat(exists(file)).isTrue();
    }

    // The jobs

    @Test
    void doesNothingWithoutAStorageService() {
        UUID inTheTrash = upload(asha);
        moveToTrash(inTheTrash, "31 days");
        UUID failed = upload(asha);
        breakOff(failed, "2 hours");

        storage.switchOff();
        cleanup.deleteOldFiles();
        cleanup.deleteFailedUploads();

        assertThat(exists(inTheTrash)).isTrue();
        assertThat(exists(failed)).isTrue();
        assertThat(countTriesOf(inTheTrash) + countTriesOf(failed)).isZero();
    }

    // Helpers

    private long countUploadsOfToday() {
        return repository.countUploadedBytes(asha, UploadService.oneDayAgo(), UploadService.failedBefore());
    }

    private UUID upload(UUID owner) {
        var file = new MockMultipartFile("file", "goa.jpg", "image/jpeg", content.getBytes(StandardCharsets.UTF_8));

        return uploads.upload(owner, file, null).file().getId();
    }

    /** Returns the ID of the link. */
    private UUID share(UUID file) {
        shares.share(asha, file, null, NO_RULES);

        return jdbc.sql("SELECT shared_item_id FROM files WHERE id = ?")
                .param(file)
                .query(UUID.class)
                .single();
    }

    private void moveToTrash(UUID file, String ago) {
        files.moveToTrash(asha, file);
        jdbc.sql("UPDATE files SET deleted_at = now() - CAST(? AS INTERVAL) WHERE id = ?")
                .params(ago, file)
                .update();
    }

    /** As if the server had stopped before the end of the upload. */
    private void breakOff(UUID file, String ago) {
        jdbc.sql("UPDATE files SET uploaded_at = NULL, created_at = now() - CAST(? AS INTERVAL) WHERE id = ?")
                .params(ago, file)
                .update();
    }

    private void endTheWaitOf(UUID file) {
        jdbc.sql("UPDATE job_tries SET next_try_at = now() WHERE item_id = ?")
                .param(file)
                .update();
    }

    private FileKey keyOf(UUID file) {
        return new FileKey(jdbc.sql("SELECT storage_key FROM files WHERE id = ?")
                .param(file)
                .query(String.class)
                .single());
    }

    private boolean exists(UUID file) {
        return count("SELECT count(*) FROM files WHERE id = ?", file) == 1;
    }

    private boolean linkExists(UUID link) {
        return count("SELECT count(*) FROM shared_items WHERE id = ?", link) == 1;
    }

    private int countTriesOf(UUID file) {
        return count("SELECT count(*) FROM job_tries WHERE item_id = ?", file);
    }

    private int count(String query, UUID id) {
        return jdbc.sql(query).param(id).query(Integer.class).single();
    }

    /** Says if somebody waits for the lock on a row. */
    private boolean someoneWaits() {
        return jdbc.sql("SELECT count(*) FROM pg_stat_activity WHERE wait_event_type = 'Lock'")
                        .query(Integer.class)
                        .single()
                > 0;
    }
}
