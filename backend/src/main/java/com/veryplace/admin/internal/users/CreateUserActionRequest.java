package com.veryplace.admin.internal.users;

import com.veryplace.account.AccountBlockReason;
import com.veryplace.common.UserInput;
import com.veryplace.common.ValidPassword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

record CreateUserActionRequest(
        @NotNull UserAction action,

        @Schema(description = "Only for BLOCK. The user reads it.")
        AccountBlockReason reason,

        @Schema(description = "Why, for the history. DELETE needs it, and BLOCK with OTHER. Users never see it.")
        @Size(max = 1000)
        String note,

        @Schema(description = "The password of the admin. Only for BLOCK and DELETE.")
        @Size(max = ValidPassword.MAX_BYTES)
        String currentPassword,

        @Schema(description = "Only for REMOVE_USERNAME: the current one or an old one.") @Size(max = 100)
        String username,

        @Schema(description = "Only for LOG_OUT_DEVICE.") UUID deviceId) {

    CreateUserActionRequest {
        if (note != null) {
            note = UserInput.removeSpacesAround(note);
            note = note.isEmpty() ? null : note;
        }
    }

    /** Leaves the password out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "CreateUserActionRequest[action=%s]".formatted(action);
    }
}
