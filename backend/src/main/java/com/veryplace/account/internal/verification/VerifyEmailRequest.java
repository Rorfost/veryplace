package com.veryplace.account.internal.verification;

import com.veryplace.account.internal.shared.ValidPassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/** The password only has a size limit here. The rules for a new password were checked at sign-up. */
record VerifyEmailRequest(
        @NotBlank @Size(max = 100) String token,

        @NotEmpty @Size(max = ValidPassword.MAX_BYTES) String password) {

    /** Leaves both secrets out, so they can never appear in the logs. */
    @Override
    public String toString() {
        return "VerifyEmailRequest[hidden]";
    }
}
