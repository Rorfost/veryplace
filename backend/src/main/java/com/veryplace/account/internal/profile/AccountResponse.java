package com.veryplace.account.internal.profile;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/**
 * @param username empty until the user chooses one
 * @param hasPassword false for people who only log in with Google
 */
record AccountResponse(
        UUID id,
        String name,
        String email,
        @Schema(nullable = true) String username,
        boolean hasPassword) {}
