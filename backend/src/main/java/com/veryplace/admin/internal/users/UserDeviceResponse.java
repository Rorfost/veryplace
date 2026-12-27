package com.veryplace.admin.internal.users;

import com.veryplace.common.LoginSession;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * @param browser empty when we do not know it
 * @param system empty when we do not know it
 */
record UserDeviceResponse(
        UUID id,
        @Schema(nullable = true, example = "Chrome") String browser,
        @Schema(nullable = true, example = "Windows") String system,
        Instant lastUsedAt) {

    static UserDeviceResponse from(LoginSession session) {
        return new UserDeviceResponse(session.id(), session.browser(), session.system(), session.lastUsedAt());
    }
}
