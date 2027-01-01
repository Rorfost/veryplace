package com.veryplace.feedback;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * What one person wrote about a shared item. We do not know who it was.
 *
 * @param link what the person saw
 * @param email only when the person wants an answer. Nobody checked if it belongs to this person
 */
public record ContentReport(
        UUID id,
        ReportReason reason,
        @Schema(nullable = true) String details,
        @Schema(example = "/s/raj/my-guide") String link,
        @Schema(nullable = true) String email,
        Instant sentAt) {

    /** Leaves the text and the email out, because this could appear in the logs. */
    @Override
    public String toString() {
        return "ContentReport[id=%s]".formatted(id);
    }
}
