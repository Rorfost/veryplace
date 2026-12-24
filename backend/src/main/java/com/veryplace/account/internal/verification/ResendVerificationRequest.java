package com.veryplace.account.internal.verification;

import com.veryplace.account.internal.shared.UserInput;
import com.veryplace.account.internal.shared.ValidEmail;

record ResendVerificationRequest(@ValidEmail String email) {

    ResendVerificationRequest {
        email = UserInput.removeSpacesAround(email);
    }
}
