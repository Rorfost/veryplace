package com.veryplace.access.internal.web;

import com.veryplace.access.Right;
import com.veryplace.common.UserInput;
import com.veryplace.common.ValidEmail;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Locale;

/**
 * Has a username or an email, and never both.
 *
 * @param username in any letter case
 * @param email the access waits for an account with exactly this email
 * @param right VIEW or EDIT. A file has only VIEW
 */
record AddPersonRequest(
        @Schema(nullable = true) @Size(max = 100, message = "is too long")
        String username,

        @Schema(nullable = true) @ValidEmail String email,
        @NotNull(message = "must be a right") Right right) {

    AddPersonRequest {
        username = clean(username);
        email = clean(email);
    }

    @Schema(hidden = true)
    @AssertTrue(message = "or a username is needed, and not both")
    boolean isOnePerson() {
        return (username == null) != (email == null);
    }

    private static String clean(String text) {
        String clean = text == null ? "" : UserInput.removeSpacesAround(text).toLowerCase(Locale.ROOT);

        return clean.isEmpty() ? null : clean;
    }

    /** Leaves out the person, because this could appear in the logs. */
    @Override
    public String toString() {
        return "AddPersonRequest[right=%s]".formatted(right);
    }
}
