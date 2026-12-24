package com.veryplace.account.internal.login;

import com.veryplace.account.internal.shared.UserInput;
import com.veryplace.account.internal.shared.ValidEmail;
import com.veryplace.account.internal.shared.ValidPassword;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/** The password only has a size limit here. The rules for a new password were checked at sign-up. */
record LoginRequest(
        @ValidEmail String email,

        @NotEmpty @Size(max = ValidPassword.MAX_BYTES) String password,

        Boolean keepLoggedIn) {

    LoginRequest {
        email = UserInput.removeSpacesAround(email);

        // Off when the browser does not send it.
        keepLoggedIn = Boolean.TRUE.equals(keepLoggedIn);
    }

    /** Leaves the password out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "LoginRequest[email=%s, keepLoggedIn=%s]".formatted(email, keepLoggedIn);
    }
}
