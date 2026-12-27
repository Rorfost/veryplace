package com.veryplace.feedback.internal.screenshots;

import com.veryplace.common.DueWork;
import com.veryplace.feedback.internal.persistence.ScreenshotRepository;
import com.veryplace.storage.FileStorage;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Deletes old screenshots, and ones that no message uses. The message itself stays longer. */
@Component
@RequiredArgsConstructor
class ScreenshotCleanup {

    /** A picture can show more than the user wanted, and it needs much more space than a text. */
    private static final Duration KEEP_SCREENSHOTS = Duration.ofDays(90);

    /** A new one belongs to its message only when it is in the storage. This is much longer than it takes. */
    private static final Duration TIME_TO_SAVE = Duration.ofHours(1);

    private static final int AT_ONCE = 1000;

    private final ScreenshotRepository screenshots;
    private final FileStorage storage;
    private final DueWork dueWork;

    @Scheduled(initialDelay = 1, fixedDelay = 60, timeUnit = TimeUnit.MINUTES)
    void deleteOld() {
        if (!storage.isOn()) {
            return;
        }

        Instant now = Instant.now();
        var due = screenshots.findDue(now.minus(KEEP_SCREENSHOTS), now.minus(TIME_TO_SAVE), AT_ONCE);

        dueWork.run("delete-old-screenshots", due, this::delete);
    }

    /** An old screenshot never gets younger, and nobody can use one again. So it is still due here. */
    private void delete(UUID screenshotId) {
        screenshots.findById(screenshotId).ifPresent(screenshot -> {
            storage.delete(screenshot.getStorageKey());
            screenshots.deleteById(screenshotId);
        });
    }
}
