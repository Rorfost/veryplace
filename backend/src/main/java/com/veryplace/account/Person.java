package com.veryplace.account;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What other people may see of a user. Never the email address.
 *
 * @param username empty until the user chooses one
 * @param photoUrl where the profile photo is. Empty when the user has none
 */
public record Person(
        String name,
        @Schema(nullable = true) String username,
        @Schema(nullable = true) String photoUrl) {

    /** Leaves out everything, because this could appear in the logs. */
    @Override
    public String toString() {
        return "Person[hidden]";
    }
}
