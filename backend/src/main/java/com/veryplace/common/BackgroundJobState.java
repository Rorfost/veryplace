package com.veryplace.common;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/**
 * How a background job is doing.
 *
 * @param lastRunAt when the last run ended
 * @param lastWorkedAt when a run ended without an error for the last time
 * @param failedItems how many single things failed, such as files that the storage could not delete. The job works
 *     through the rest and tries them again
 * @param nextTryAt when the first of them gets its next try
 */
public record BackgroundJobState(
        String name,
        Status status,
        @Schema(nullable = true) Instant lastRunAt,
        @Schema(nullable = true) Instant lastWorkedAt,
        long failedItems,
        @Schema(nullable = true) Instant nextTryAt) {

    public enum Status {
        /** It has not run yet, because the app is new or has just started. */
        NEW,
        RUNNING,
        WORKED,
        FAILED,
        /** It should have run long ago. */
        LATE
    }

    /** Somebody has to look at it. */
    public boolean hasProblem() {
        return status == Status.FAILED || status == Status.LATE;
    }
}
