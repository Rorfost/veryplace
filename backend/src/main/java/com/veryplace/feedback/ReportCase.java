package com.veryplace.feedback;

import com.veryplace.sharing.SharedItemKind;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * All reports about one shared item.
 *
 * @param link the one in the newest report. After a new name, it can lead to nothing
 * @param reasons only the ones that somebody chose, the most frequent one first
 */
public record ReportCase(
        UUID id,
        WorkStatus status,
        SharedItemKind kind,
        @Schema(example = "/s/raj/my-trip") String link,
        List<ReasonCount> reasons,
        Instant lastReportAt) {

    /** @param reports how many people chose it */
    public record ReasonCount(ReportReason reason, long reports) {}
}
