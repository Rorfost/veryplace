package com.veryplace.access.internal.web;

import com.veryplace.access.Right;
import com.veryplace.common.UserInput;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Locale;

/**
 * @param username in any letter case
 * @param right VIEW or EDIT. A file has only VIEW
 */
record AddPersonRequest(
        @NotBlank(message = "must not be empty") @Size(max = 100, message = "is too long")
        String username,

        @NotNull(message = "must be a right") Right right) {

    AddPersonRequest {
        username =
                username == null ? null : UserInput.removeSpacesAround(username).toLowerCase(Locale.ROOT);
    }

    /** Leaves out the username, because this could appear in the logs. */
    @Override
    public String toString() {
        return "AddPersonRequest[right=%s]".formatted(right);
    }
}
