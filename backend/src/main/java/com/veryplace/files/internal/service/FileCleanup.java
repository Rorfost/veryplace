package com.veryplace.files.internal.service;

import com.veryplace.common.DueWork;
import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.sharing.SharingService;
import com.veryplace.storage.FileStorage;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

/**
 * Deletes files for good. The content always leaves the storage first, and then the row leaves the database, because
 * only the row knows where the content is.
 */
@Service
@RequiredArgsConstructor
public class FileCleanup {

    /** For this time, the owner can take a file out of the trash. */
    private static final Duration TIME_IN_THE_TRASH = Duration.ofDays(30);

    /** Much longer than any upload takes. */
    private static final Duration TIME_FOR_AN_UPLOAD = Duration.ofHours(1);

    private static final int AT_ONCE = 1000;

    private final FileRepository files;
    private final FileStorage storage;
    private final SharingService sharing;
    private final DueWork dueWork;
    private final TransactionOperations transactions;

    /** An upload that broke off leaves a row, and sometimes also its content. */
    @Scheduled(initialDelay = 1, fixedDelay = 60, timeUnit = TimeUnit.MINUTES)
    public void deleteFailedUploads() {
        if (!storage.isOn()) {
            return;
        }

        Instant startedBefore = Instant.now().minus(TIME_FOR_AN_UPLOAD);

        dueWork.run("delete-failed-uploads", files.findFailedUploads(startedBefore, AT_ONCE), this::deleteFailedUpload);
    }

    @Scheduled(initialDelay = 1, fixedDelay = 60, timeUnit = TimeUnit.MINUTES)
    public void deleteOldFiles() {
        if (!storage.isOn()) {
            return;
        }

        dueWork.run("delete-old-files", files.findOldInTheTrash(endOfTheTrash(), AT_ONCE), this::deleteOldFile);
    }

    private void deleteFailedUpload(UUID fileId) {
        files.findUnfinished(fileId).ifPresent(file -> {
            storage.delete(file.getStorageKey());
            files.deleteUnfinished(fileId);
        });
    }

    private void deleteOldFile(UUID fileId) {
        // If the owner takes the file out of the trash right now, this waits and then finds nothing. After it, the time
        // is over and nobody can take the file out anymore.
        Optional<FileEntity> file = transactions.execute(_ -> files.findAndLockOldInTheTrash(fileId, endOfTheTrash()));

        if (file.isEmpty()) {
            return;
        }

        storage.delete(file.get().getStorageKey());

        transactions.executeWithoutResult(
                _ -> files.findAndLockOldInTheTrash(fileId, endOfTheTrash()).ifPresent(this::forget));
    }

    private void forget(FileEntity file) {
        UUID link = file.getSharedItemId();

        if (link != null && !sharing.deleteUnlessBlocked(link)) {
            files.rememberBlocked(link, file.getSha256());
        }

        files.deleteForGood(file.getId());
    }

    private static Instant endOfTheTrash() {
        return Instant.now().minus(TIME_IN_THE_TRASH);
    }
}
