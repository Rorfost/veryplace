package com.veryplace.files.internal.service;

import com.veryplace.common.BackgroundJob;
import com.veryplace.common.DueWork;
import com.veryplace.common.ItemsDeleted;
import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.sharing.SharingService;
import com.veryplace.storage.FileStorage;
import com.veryplace.trash.TrashTime;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

/**
 * Deletes files for good. The content always leaves the storage first, and then the row leaves the database, because
 * only the row knows where the content is.
 */
@Service
@RequiredArgsConstructor
public class FileCleanup {

    private static final String FAILED_UPLOADS = "delete-failed-uploads";
    private static final String OLD_FILES = "delete-old-files";

    /** Much longer than any upload takes. */
    private static final Duration TIME_FOR_AN_UPLOAD = Duration.ofHours(1);

    /** One day longer than the list of waiting things, which knows who sent a file. */
    private static final Duration LONGEST_WAIT = Duration.ofDays(31);

    private static final int AT_ONCE = 1000;

    private final FileRepository files;
    private final FileStorage storage;
    private final SharingService sharing;
    private final DueWork dueWork;
    private final TransactionOperations transactions;
    private final ApplicationEventPublisher events;

    /** An upload that broke off leaves a row, and sometimes also its content. */
    @BackgroundJob(FAILED_UPLOADS)
    public void deleteFailedUploads() {
        if (!storage.isOn()) {
            return;
        }

        Instant startedBefore = Instant.now().minus(TIME_FOR_AN_UPLOAD);

        dueWork.run(FAILED_UPLOADS, files.findFailedUploads(startedBefore, AT_ONCE), this::deleteFailedUpload);
    }

    @BackgroundJob(OLD_FILES)
    public void deleteOldFiles() {
        if (!storage.isOn()) {
            return;
        }

        files.refuseWaitingFrom(Instant.now().minus(LONGEST_WAIT));
        dueWork.run(OLD_FILES, files.findOldInTheTrash(TrashTime.oldestDeletion(), AT_ONCE), this::deleteOldFile);
        files.forgetUploadsBefore(UploadService.oneDayAgo());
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
        Optional<FileEntity> lastWithItsContent = transactions.execute(_ -> {
            // Somebody who saves a copy right now waits for this, or we wait and then see the copy.
            files.lockUploads();

            Optional<FileEntity> file = files.findAndLockOldInTheTrash(fileId, TrashTime.oldestDeletion());

            if (file.isPresent()
                    && files.isContentUsedByOthers(file.get().getStorageKey().value(), fileId)) {
                forget(file.get());
                return Optional.empty();
            }

            return file;
        });

        if (lastWithItsContent.isEmpty()) {
            return;
        }

        // Nobody can copy the file anymore, so the content cannot get a new user in this moment.
        storage.delete(lastWithItsContent.get().getStorageKey());

        transactions.executeWithoutResult(_ -> files.findAndLockOldInTheTrash(fileId, TrashTime.oldestDeletion())
                .ifPresent(this::forget));
    }

    private void forget(FileEntity file) {
        UUID link = file.getSharedItemId();

        if (link != null && !sharing.deleteUnlessBlocked(link)) {
            files.rememberBlocked(link, file.getSha256());
        }

        // The file can have more links than the main one.
        sharing.deleteLinksTo(file.getAccountId(), List.of(file.getId()));
        files.rememberUpload(file.getId(), UploadService.oneDayAgo());
        files.deleteForGood(file.getId());
        events.publishEvent(new ItemsDeleted(file.getAccountId(), List.of(file.getId())));
    }
}
