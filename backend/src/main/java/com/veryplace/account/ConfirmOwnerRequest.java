package com.veryplace.account;

import com.veryplace.common.UserInput;
import com.veryplace.common.ValidPassword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import java.util.Locale;

/**
 * Shows that the owner sits in front of the screen, before something important. The account decides which of the two it
 * needs, not the user.
 */
public record ConfirmOwnerRequest(
        @Schema(description = "For an account with a password") @Size(max = ValidPassword.MAX_BYTES)
        String currentPassword,

        @Schema(description = "For an account without a password. The user types it, so nothing happens by mistake")
        @Size(max = 100)
        String username) {

    public ConfirmOwnerRequest {
        if (username != null) {
            username = UserInput.removeSpacesAround(username).toLowerCase(Locale.ROOT);
        }
    }

    /** Leaves the password out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "ConfirmOwnerRequest[hidden]";
    }
}
