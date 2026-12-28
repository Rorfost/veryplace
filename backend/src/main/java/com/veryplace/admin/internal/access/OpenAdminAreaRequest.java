package com.veryplace.admin.internal.access;

import com.veryplace.common.ValidPassword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** @param code from the authenticator app of the admin */
record OpenAdminAreaRequest(
        @NotEmpty @Size(max = ValidPassword.MAX_BYTES) String password,

        @NotNull @Pattern(regexp = "[0-9]{6}", message = "must have 6 digits") @Schema(example = "123456")
        String code) {

    /** Leaves both out, so they can never appear in the logs. */
    @Override
    public String toString() {
        return "OpenAdminAreaRequest[hidden]";
    }
}
