package com.veryplace.account.internal.photo;

import com.veryplace.account.internal.persistence.AccountPhotoRepository;
import com.veryplace.common.DueWork;
import com.veryplace.storage.FileStorage;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Deletes photos that no account uses: old ones, removed ones, and ones that never arrived in the storage. */
@Component
@RequiredArgsConstructor
public class PhotoCleanup {

    /** A new photo belongs to its account only when it is in the storage. This is much longer than it takes. */
    private static final Duration TIME_TO_SAVE = Duration.ofHours(1);

    private static final int AT_ONCE = 1000;

    private final AccountPhotoRepository photos;
    private final FileStorage storage;
    private final DueWork dueWork;

    @Scheduled(initialDelay = 1, fixedDelay = 60, timeUnit = TimeUnit.MINUTES)
    public void deleteUnused() {
        if (!storage.isOn()) {
            return;
        }

        Instant createdBefore = Instant.now().minus(TIME_TO_SAVE);

        dueWork.run("delete-unused-photos", photos.findUnused(createdBefore, AT_ONCE), this::delete);
    }

    /** Nobody can use an old photo again, so it is still unused here. */
    private void delete(UUID photoId) {
        photos.findById(photoId).ifPresent(photo -> {
            storage.delete(photo.getStorageKey());
            photos.deleteById(photoId);
        });
    }
}
