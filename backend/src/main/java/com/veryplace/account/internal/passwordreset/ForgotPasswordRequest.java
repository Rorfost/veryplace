package com.veryplace.account.internal.passwordreset;

import com.veryplace.account.internal.shared.ValidEmail;
import com.veryplace.common.UserInput;

record ForgotPasswordRequest(@ValidEmail String email) {

    ForgotPasswordRequest {
        email = UserInput.removeSpacesAround(email);
    }
}
