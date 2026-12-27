package com.veryplace.account;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * One user in a list of the admin.
 *
 * @param username empty when the user did not choose one yet
 */
public record User(
        UUID id,
        @Schema(nullable = true) String username,
        String name,
        String email,
        UserStatus status,
        Instant signedUpAt) {

    /** Leaves out the private data, because this could appear in the logs. */
    @Override
    public String toString() {
        return "User[id=%s]".formatted(id);
    }
}
