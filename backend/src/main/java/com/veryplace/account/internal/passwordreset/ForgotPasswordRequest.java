package com.veryplace.account.internal.passwordreset;

import com.veryplace.common.UserInput;
import com.veryplace.common.ValidEmail;
import jakarta.validation.constraints.NotNull;

record ForgotPasswordRequest(@NotNull @ValidEmail String email) {

    ForgotPasswordRequest {
        email = UserInput.removeSpacesAround(email);
    }
}
