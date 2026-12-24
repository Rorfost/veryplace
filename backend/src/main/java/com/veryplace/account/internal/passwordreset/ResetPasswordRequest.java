package com.veryplace.account.internal.passwordreset;

import com.veryplace.account.internal.shared.ValidPassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record ResetPasswordRequest(
        @NotBlank @Size(max = 100) String token,

        @ValidPassword String newPassword) {

    /** Leaves both secrets out, so they can never appear in the logs. */
    @Override
    public String toString() {
        return "ResetPasswordRequest[hidden]";
    }
}
