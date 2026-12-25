package com.veryplace.account.internal.emailchange;

import com.veryplace.account.internal.shared.ValidPassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record UndoEmailChangeRequest(
        @NotBlank @Size(max = 100) String token,

        @ValidPassword String newPassword) {

    /** Leaves both secrets out, so they can never appear in the logs. */
    @Override
    public String toString() {
        return "UndoEmailChangeRequest[hidden]";
    }
}
