package com.veryplace.account.internal.securityhistory;

import com.veryplace.account.internal.persistence.SecurityEventEntity;
import com.veryplace.account.internal.persistence.SecurityEventKind;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * @param browser empty when we do not know it
 * @param system empty when we do not know it
 */
record SecurityEventResponse(
        UUID id,
        SecurityEventKind kind,
        @Schema(nullable = true, example = "Chrome") String browser,
        @Schema(nullable = true, example = "Windows") String system,
        Instant createdAt) {

    static SecurityEventResponse from(SecurityEventEntity event) {
        return new SecurityEventResponse(
                event.getId(), event.getKind(), event.getBrowser(), event.getSystem(), event.getCreatedAt());
    }
}
