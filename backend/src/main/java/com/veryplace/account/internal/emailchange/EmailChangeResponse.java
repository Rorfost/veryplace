package com.veryplace.account.internal.emailchange;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/**
 * @param newEmail waits until the user opens the link in its inbox. Empty when no change waits
 * @param nextChangeAt when the user can change the email again. Empty when it is possible now
 */
record EmailChangeResponse(
        @Schema(nullable = true) String newEmail,
        @Schema(nullable = true) Instant nextChangeAt) {}
