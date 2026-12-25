package com.veryplace.account.internal.emailchange;

import com.veryplace.account.internal.shared.UserInput;
import com.veryplace.account.internal.shared.ValidEmail;
import com.veryplace.account.internal.shared.ValidPassword;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/** The current password only has a size limit here. Its rules may have been different before. */
record ChangeEmailRequest(
        @ValidEmail String newEmail,
        @NotEmpty @Size(max = ValidPassword.MAX_BYTES) String currentPassword) {

    ChangeEmailRequest {
        newEmail = UserInput.removeSpacesAround(newEmail);
    }

    /** Leaves the password out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "ChangeEmailRequest[hidden]";
    }
}
