package com.veryplace.feedback.internal.screenshots;

import com.veryplace.common.Pictures;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.feedback.errors.FeedbackNotFoundException;
import com.veryplace.feedback.errors.ScreenshotNotFoundException;
import com.veryplace.feedback.errors.ScreenshotsOffException;
import com.veryplace.feedback.internal.persistence.FeedbackRepository;
import com.veryplace.feedback.internal.persistence.ScreenshotEntity;
import com.veryplace.feedback.internal.persistence.ScreenshotRepository;
import com.veryplace.storage.FileKey;
import com.veryplace.storage.FileStorage;
import com.veryplace.storage.StorageUsage;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;

/** The picture that a user can add to a message. {@link ScreenshotCleanup} deletes it later. */
@Service
@RequiredArgsConstructor
public class ScreenshotService implements StorageUsage {

    /** More than messages, because a picture can fail. */
    private static final RateLimit PER_HOUR = new RateLimit("feedback-screenshot", 10, Duration.ofHours(1));

    /** Our website sends the picture right after the message. */
    private static final Duration TIME_TO_ADD = Duration.ofHours(1);

    /** In pixels. A picture of a long page can be this high. */
    private static final int MAX_SIDE = 8192;

    /** As many as 2048 x 2048. Our website makes a larger picture smaller. */
    private static final int MAX_PIXELS = 4_194_304;

    private final FeedbackRepository feedback;
    private final ScreenshotRepository screenshots;
    private final FileStorage storage;
    private final RateLimiter rateLimiter;
    private final TransactionOperations transactions;

    /**
     * Draws the picture again and saves it. It can take seconds, so do not call it inside a transaction.
     *
     * @throws InvalidScreenshotException when this is not a picture that we can read
     */
    void add(UUID accountId, UUID feedbackId, InputStream picture) {
        if (!storage.isOn()) {
            throw new ScreenshotsOffException();
        }

        rateLimiter.check(PER_HOUR, accountId.toString());
        checkMessage(accountId, feedbackId);

        byte[] copy = drawAgain(picture);

        // The row comes first. After a crash, we still know the key and can delete the picture.
        ScreenshotEntity screenshot = screenshots.save(new ScreenshotEntity(FileKey.create(), copy.length));
        storage.save(screenshot.getStorageKey(), new ByteArrayResource(copy));

        transactions.executeWithoutResult(
                _ -> feedback.findById(feedbackId).ifPresent(message -> message.changeScreenshot(screenshot.getId())));
    }

    /**
     * Only the admin may see a picture, so check that first. Always close the picture.
     *
     * @param screenshotId {@code null} when the message has none
     */
    public InputStream open(UUID screenshotId) {
        if (!storage.isOn()) {
            throw new ScreenshotsOffException();
        }

        return Optional.ofNullable(screenshotId)
                .flatMap(screenshots::findById)
                .map(screenshot -> storage.open(screenshot.getStorageKey()))
                .orElseThrow(ScreenshotNotFoundException::new);
    }

    /** Also counts screenshots that wait for {@link ScreenshotCleanup}. */
    @Override
    @Transactional(readOnly = true)
    public long countBytes() {
        return screenshots.countBytes();
    }

    private void checkMessage(UUID accountId, UUID feedbackId) {
        Instant oldest = Instant.now().minus(TIME_TO_ADD);

        if (feedback.findByIdAndAccountIdAndCreatedAtAfter(feedbackId, accountId, oldest)
                .isEmpty()) {
            throw new FeedbackNotFoundException();
        }
    }

    private static byte[] drawAgain(InputStream content) {
        BufferedImage picture =
                Pictures.open(content, MAX_SIDE, MAX_PIXELS).orElseThrow(InvalidScreenshotException::new);

        return Pictures.drawJpeg(picture, picture.getWidth(), picture.getHeight());
    }
}
