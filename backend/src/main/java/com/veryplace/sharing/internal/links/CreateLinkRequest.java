package com.veryplace.sharing.internal.links;

import com.veryplace.common.UserInput;
import jakarta.validation.constraints.NotBlank;

/** @param targetUrl the page that the short link opens. {@link TargetUrls} checks it */
record CreateLinkRequest(@NotBlank String targetUrl) {

    CreateLinkRequest {
        targetUrl = UserInput.removeSpacesAround(targetUrl);
    }

    /** Leaves the address out, because it can contain a secret, and this could appear in the logs. */
    @Override
    public String toString() {
        return "CreateLinkRequest[hidden]";
    }
}
