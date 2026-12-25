package com.veryplace.account.internal.deletion;

import com.veryplace.account.internal.shared.UserInput;
import com.veryplace.account.internal.shared.ValidPassword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import java.util.Locale;

/** The account decides which of the two it needs, not the user. */
record DeleteAccountRequest(
        @Schema(description = "For an account with a password") @Size(max = ValidPassword.MAX_BYTES)
        String currentPassword,

        @Schema(
                description =
                        "For an account without a password. The user types it, so nobody deletes an account by mistake")
        @Size(max = 100)
        String username) {

    DeleteAccountRequest {
        if (username != null) {
            username = UserInput.removeSpacesAround(username).toLowerCase(Locale.ROOT);
        }
    }

    /** Leaves the password out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "DeleteAccountRequest[hidden]";
    }
}
