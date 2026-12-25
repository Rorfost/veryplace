package com.veryplace.account.internal.verification;

import com.veryplace.account.internal.shared.ValidEmail;
import com.veryplace.common.UserInput;

record ResendVerificationRequest(@ValidEmail String email) {

    ResendVerificationRequest {
        email = UserInput.removeSpacesAround(email);
    }
}
