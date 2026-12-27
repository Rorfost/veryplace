package com.veryplace.account.internal.verification;

import com.veryplace.common.UserInput;
import com.veryplace.common.ValidEmail;
import jakarta.validation.constraints.NotNull;

record ResendVerificationRequest(@NotNull @ValidEmail String email) {

    ResendVerificationRequest {
        email = UserInput.removeSpacesAround(email);
    }
}
