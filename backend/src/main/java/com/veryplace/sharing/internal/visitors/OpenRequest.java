package com.veryplace.sharing.internal.visitors;

import com.veryplace.common.ValidPassword;
import jakarta.validation.constraints.Size;

/** @param password only for an item that has one */
record OpenRequest(@Size(max = ValidPassword.MAX_BYTES) String password) {

    /** Leaves the password out, so it can never appear in the logs. */
    @Override
    public String toString() {
        return "OpenRequest[hidden]";
    }
}
