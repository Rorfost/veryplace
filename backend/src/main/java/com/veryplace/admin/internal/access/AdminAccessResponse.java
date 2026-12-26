package com.veryplace.admin.internal.access;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.servlet.http.HttpSession;
import java.time.Instant;

/** @param openUntil when the area locks by itself, if nobody uses it before. Empty while it is locked */
record AdminAccessResponse(@Schema(nullable = true) Instant openUntil) {

    static AdminAccessResponse of(HttpSession login) {
        return new AdminAccessResponse(AdminLock.findEnd(login, Instant.now()).orElse(null));
    }
}
