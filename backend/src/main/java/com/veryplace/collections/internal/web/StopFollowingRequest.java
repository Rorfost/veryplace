package com.veryplace.collections.internal.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** @param key from the link in the email */
record StopFollowingRequest(@NotBlank @Size(max = 100) String key) {

    /** Leaves out the key, because this could appear in the logs. */
    @Override
    public String toString() {
        return "StopFollowingRequest[hidden]";
    }
}
