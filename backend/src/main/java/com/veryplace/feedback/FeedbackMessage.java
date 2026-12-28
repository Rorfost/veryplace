package com.veryplace.feedback;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * What a user told us.
 *
 * @param page where the user was. Empty when we do not know it. The same is true for everything about the browser
 * @param hasScreenshot false when there was none, and after we deleted it
 */
public record FeedbackMessage(
        UUID id,
        WorkStatus status,
        FeedbackKind kind,
        String message,
        @Schema(nullable = true, example = "/links") String page,
        @Schema(nullable = true, example = "Chrome") String browser,
        @Schema(nullable = true, example = "Windows") String system,
        @Schema(nullable = true) Integer windowWidth,
        @Schema(nullable = true) Integer windowHeight,
        boolean hasScreenshot,
        Instant sentAt) {

    /** Leaves the text out, because this could appear in the logs. */
    @Override
    public String toString() {
        return "FeedbackMessage[id=%s]".formatted(id);
    }
}
