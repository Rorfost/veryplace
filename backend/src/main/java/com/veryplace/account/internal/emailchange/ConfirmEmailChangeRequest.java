package com.veryplace.account.internal.emailchange;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record ConfirmEmailChangeRequest(@NotBlank @Size(max = 100) String token) {

    /** Leaves the code out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "ConfirmEmailChangeRequest[hidden]";
    }
}
