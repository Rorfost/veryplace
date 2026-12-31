package com.veryplace.files.internal.service;

import com.veryplace.common.ApiException;
import com.veryplace.controls.AppSwitch;
import com.veryplace.controls.AppSwitches;
import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.persistence.FileRepository;
import com.veryplace.files.internal.persistence.FileTraffic;
import com.veryplace.files.internal.persistence.FileTraffic.UsedBy;
import com.veryplace.storage.FileStorage;
import com.veryplace.storage.StorageException;
import com.veryplace.storage.UnsupportedContentException;
import com.veryplace.trash.TrashTime;
import java.time.Instant;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.util.unit.DataSize;

/**
 * Saves a new file within all limits. The row in the database comes first, and then the content goes to the storage. So we
 * always know the key of everything in the storage, also after a crash.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class FileSaver {

    private static final DataSize MAX_PER_DAY = DataSize.ofMegabytes(200);

    /** One other person can use only one part of the space of an owner. So nobody fills it alone. */
    private static final int PARTS_OF_THE_SPACE = 4;

    private final FileStorage storage;
    private final FileRepository files;
    private final FileTraffic traffic;
    private final UsedSpace usedSpace;
    private final UsageProperties limits;
    private final DefaultStorageLimits userLimits;
    private final AppSwitches switches;
    private final TransactionOperations transactions;

    /** Before a new file. A file that is there already still opens when the admin turned uploads off. */
    void checkStorage() {
        if (!storage.isOn()) {
            throw new FilesOffException();
        }

        switches.check(AppSwitch.UPLOADS);
    }

    /**
     * Takes seconds for a large file. Do not call it inside a transaction.
     *
     * @param content can be opened more than once
     * @param afterSaving gets the ID, in the transaction that makes the file visible. When it fails, there is no file
     */
    void save(FileEntity file, Resource content, Consumer<UUID> afterSaving) {
        transactions.executeWithoutResult(_ -> saveWithinTheLimits(file));
        sendToStorage(file, content);
        finish(file, afterSaving);
        traffic.add(file.getAccountId(), UsedBy.OWNER, FileDownloads.today(), file.getSizeBytes());
    }

    /**
     * A copy needs no new space in the storage, so only the space of its owner counts. Call it in a transaction.
     *
     * @throws ApiException when the owner has not enough space
     */
    void saveCopy(FileEntity copy) {
        files.lockUploads();
        checkSpaceOfTheOwner(copy);
        files.save(copy);
    }

    /** How much more this user can have, or {@code null} without a limit. Call {@link FileRepository#lockUploads} before. */
    Long findFreeSpace(UUID accountId) {
        DataSize max = userLimits.findMaxOf(accountId);

        return max == null
                ? null
                : max.toBytes()
                        - files.countBytesOf(accountId, UploadService.failedBefore(), TrashTime.oldestDeletion());
    }

    private void finish(FileEntity file, Consumer<UUID> afterSaving) {
        try {
            transactions.executeWithoutResult(_ -> {
                files.markAsUploaded(file.getId(), Instant.now());
                afterSaving.accept(file.getId());
            });
        } catch (ApiException exception) {
            forget(file);
            throw exception;
        }
    }

    private void saveWithinTheLimits(FileEntity file) {
        // Uploads at the same moment must wait for each other. Otherwise all of them would see the same numbers.
        files.lockUploads();

        // Everybody without an account is the same person here, and has other limits.
        if (!file.isFromGuest()
                && isTooMuch(
                        files.countUploadedBytes(
                                file.getUploaderId(), UploadService.oneDayAgo(), UploadService.failedBefore()),
                        file,
                        MAX_PER_DAY)) {
            throw new DailyUploadLimitException();
        }

        checkSpaceOfTheOwner(file);

        if (isTooMuch(usedSpace.countBytes(), file, limits.maxFiles())) {
            throw new StorageFullException();
        }

        files.save(file);
    }

    private void checkSpaceOfTheOwner(FileEntity file) {
        UUID owner = file.getAccountId();
        Instant failedBefore = UploadService.failedBefore();
        DataSize maxPerUser = userLimits.findMaxOf(owner);

        if (maxPerUser != null
                && isTooMuch(files.countBytesOf(owner, failedBefore, TrashTime.oldestDeletion()), file, maxPerUser)) {
            throw file.isFromOther() ? new OwnerStorageFullException() : new UserStorageFullException();
        }

        if (maxPerUser != null
                && file.isFromOther()
                && isTooMuch(
                        files.countBytesFrom(file.getAddedBy(), owner, failedBefore, TrashTime.oldestDeletion()),
                        file,
                        DataSize.ofBytes(maxPerUser.toBytes() / PARTS_OF_THE_SPACE))) {
            throw new OwnerStorageFullException();
        }
    }

    private static boolean isTooMuch(long usedBytes, FileEntity file, DataSize max) {
        return usedBytes + file.getSizeBytes() > max.toBytes();
    }

    private void sendToStorage(FileEntity file, Resource content) {
        try {
            storage.save(file.getStorageKey(), content);
        } catch (UnsupportedContentException exception) {
            forget(file);

            throw new WebPageNotAllowedException();
        }

        // After any other error, the row stays. The content may still arrive, and only the row knows its key.
    }

    private void forget(FileEntity file) {
        try {
            storage.delete(file.getStorageKey());
            files.deleteUnfinished(file.getId());
        } catch (StorageException exception) {
            log.warn("A refused file is still in the storage, id={}: {}", file.getId(), exception.getMessage());
        }
    }
}
