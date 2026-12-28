package com.veryplace.sharing.internal.visitors;

import com.veryplace.common.ValidPassword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/**
 * @param password only for an item that has one
 * @param referrer where the visitor was before our page. A wrong one is only ignored
 */
record OpenRequest(
        @Size(max = ValidPassword.MAX_BYTES) String password,

        @Schema(description = "The address of the page before ours. We save only its domain, such as instagram.com.")
        String referrer) {

    /** Leaves the values out, so a password can never appear in the logs. */
    @Override
    public String toString() {
        return "OpenRequest[hidden]";
    }
}
