package com.veryplace.account.internal.passwordchange;

import com.veryplace.account.internal.shared.ValidPassword;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/** The current password only has a size limit here. Its rules may have been different before. */
record ChangePasswordRequest(
        @NotEmpty @Size(max = ValidPassword.MAX_BYTES) String currentPassword,
        @ValidPassword String newPassword) {

    /** Leaves both passwords out, so they can never appear in the logs. */
    @Override
    public String toString() {
        return "ChangePasswordRequest[hidden]";
    }
}
