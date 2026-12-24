package com.veryplace.account.internal.signup;

import com.veryplace.account.internal.shared.UserInput;
import com.veryplace.account.internal.shared.ValidEmail;
import com.veryplace.account.internal.shared.ValidName;
import com.veryplace.account.internal.shared.ValidPassword;

record SignUpRequest(
        @ValidName String name,

        @ValidEmail String email,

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
