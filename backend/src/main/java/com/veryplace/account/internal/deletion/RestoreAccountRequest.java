package com.veryplace.account.internal.deletion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record RestoreAccountRequest(@NotBlank @Size(max = 100) String token) {

    /** Leaves the code out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "RestoreAccountRequest[hidden]";
    }
}
