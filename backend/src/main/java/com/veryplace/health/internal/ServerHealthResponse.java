package com.veryplace.health.internal;

import com.veryplace.health.internal.ServiceHealth.Status;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

record ServerHealthResponse(
        Status status,

        @Schema(
                description = "The start of the commit that runs. Empty when the host does not tell it",
                nullable = true)
        String version,

        Instant startedAt,
        long runningSeconds,

        @Schema(description = "The part of the memory of Java that is in use")
        long usedMemoryBytes,

        long maxMemoryBytes,

        @Schema(description = "What the app uses of the processor now. Empty while this is not known", nullable = true)
        Integer cpuPercent) {}
