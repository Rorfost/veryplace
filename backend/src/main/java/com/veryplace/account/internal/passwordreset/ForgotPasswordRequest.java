package com.veryplace.account.internal.passwordreset;

import com.veryplace.account.internal.shared.UserInput;
import com.veryplace.account.internal.shared.ValidEmail;

record ForgotPasswordRequest(@ValidEmail String email) {

    ForgotPasswordRequest {
        email = UserInput.removeSpacesAround(email);
    }
}
