package com.veryplace.account.internal.username;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/**
 * @param username empty until the user chooses one
 * @param suggestion a free username. Only for a user who has none yet
 * @param oldUsername the last one, in the 30 days after a change. The user can take it back at any time
 * @param nextChangeAt when the user can choose a new username. Empty when it is possible now
 */
record UsernameResponse(
        @Schema(nullable = true) String username,
        @Schema(nullable = true) String suggestion,
        @Schema(nullable = true) String oldUsername,
        @Schema(nullable = true) Instant nextChangeAt) {}
