package com.veryplace.account.internal.username;

import com.veryplace.account.internal.shared.UserInput;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.Locale;

/** The database has the same rule. Capital letters become small ones, so "Raj" and "raj" are the same username. */
record UsernameRequest(
        @NotNull
        @Pattern(
                regexp = "^[a-z][a-z0-9_]{2,29}$",
                message = "must have 3 to 30 letters, numbers or _, and start with a letter")
        String username) {

    UsernameRequest {
        if (username != null) {
            username = UserInput.removeSpacesAround(username).toLowerCase(Locale.ROOT);
        }
    }
}
