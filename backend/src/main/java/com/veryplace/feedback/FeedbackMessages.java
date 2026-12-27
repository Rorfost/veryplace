package com.veryplace.feedback;

import com.veryplace.feedback.errors.FeedbackNotFoundException;
import com.veryplace.feedback.errors.ScreenshotNotFoundException;
import com.veryplace.feedback.errors.ScreenshotsOffException;
import java.io.InputStream;
import java.util.UUID;

/**
 * What users told us, for the module {@code admin}. No other module may use it.
 *
 * <p>Every method with a {@code feedbackId} throws a {@link FeedbackNotFoundException} when there is no such message.
 */
public interface FeedbackMessages {

    /**
     * The newest message is first.
     *
     * @param kind {@code null} for all kinds
     * @param cursor the last message of the page before. {@code null} for the first page
     */
    FeedbackMessagePage findPage(WorkStatus status, FeedbackKind kind, UUID cursor);

    FeedbackMessageDetails find(UUID feedbackId);

    FeedbackMessageDetails changeStatus(UUID feedbackId, WorkStatus status);

    /**
     * The picture of a message, as a JPEG. Always close it.
     *
     * @throws ScreenshotNotFoundException when the message has none
     * @throws ScreenshotsOffException when no storage service is connected
     */
    InputStream openScreenshot(UUID feedbackId);
}
