package com.veryplace.account.internal.signup;

import com.veryplace.account.internal.shared.UserInput;
import com.veryplace.account.internal.shared.ValidEmail;
import com.veryplace.account.internal.shared.ValidPassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

record SignUpRequest(
        @NotBlank @Size(max = 100) @Pattern(regexp = NO_CONTROL_CHARACTERS, message = "must be on one line")
        String name,

        @ValidEmail String email,

        @ValidPassword String password) {

    // Line breaks in a name could add extra lines to an email that we send.
    // Written so that JavaScript understands it too, because it is part of the API contract.
    private static final String NO_CONTROL_CHARACTERS = "^[^\\x00-\\x1F\\x7F]*$";

    SignUpRequest {
        name = UserInput.removeSpacesAround(name);
        email = UserInput.removeSpacesAround(email);
    }

    /** Leaves the password out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "SignUpRequest[name=%s, email=%s]".formatted(name, email);
    }
}
