package com.veryplace.account.internal.sessions;

import com.veryplace.common.LoginSession;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * @param browser empty when we do not know it
 * @param system empty when we do not know it
 * @param current true for the browser that sent this request
 */
record SessionResponse(
        UUID id,
        @Schema(nullable = true, example = "Chrome") String browser,
        @Schema(nullable = true, example = "Windows") String system,
        Instant lastUsedAt,
        boolean current) {

    static SessionResponse from(LoginSession session) {
        return new SessionResponse(
                session.id(), session.browser(), session.system(), session.lastUsedAt(), session.isCurrent());
    }
}
