package com.veryplace.account.internal.web;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/** The password only has a size limit here. The rules for a new password were checked at sign-up. */
record LogInRequest(
        @ValidEmail String email,

        @NotEmpty @Size(max = ValidPassword.MAX_BYTES) String password,

        Boolean keepLoggedIn) {

    LogInRequest {
        email = UserInput.removeSpacesAround(email);

        // Off when the browser does not send it.
        keepLoggedIn = Boolean.TRUE.equals(keepLoggedIn);
    }

    /** Leaves the password out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "LogInRequest[email=%s, keepLoggedIn=%s]".formatted(email, keepLoggedIn);
    }
}
