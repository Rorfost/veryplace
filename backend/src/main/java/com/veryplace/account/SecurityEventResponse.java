package com.veryplace.account;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * @param browser empty when we do not know it
 * @param system empty when we do not know it
 */
public record SecurityEventResponse(
        UUID id,
        SecurityEventKind kind,
        @Schema(nullable = true, example = "Chrome") String browser,
        @Schema(nullable = true, example = "Windows") String system,
        Instant createdAt) {}
