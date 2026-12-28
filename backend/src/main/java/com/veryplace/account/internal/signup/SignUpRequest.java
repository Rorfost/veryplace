package com.veryplace.account.internal.signup;

import com.veryplace.account.internal.shared.ValidName;
import com.veryplace.common.UserInput;
import com.veryplace.common.ValidEmail;
import com.veryplace.common.ValidPassword;
import jakarta.validation.constraints.NotNull;

record SignUpRequest(
        @ValidName String name,

        @NotNull @ValidEmail String email,

        @ValidPassword String password) {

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
