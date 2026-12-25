package com.veryplace.sharing.internal.links;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;
import com.veryplace.common.UserInput;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;
import java.util.Locale;

/**
 * @param targetUrl the page that the short link opens. {@link TargetUrls} checks it
 * @param name the end of the link, such as "my-trip". Without it, the link gets only a code
 * @param expiresAt the link stops working at this time. Without it, the link has no end
 */
record CreateLinkRequest(
        @NotBlank String targetUrl,

        @Pattern(
                regexp = "^[a-z0-9]([a-z0-9_-]{0,48}[a-z0-9])?$",
                message = "must have 1 to 50 letters, numbers, - or _, and start and end with a letter or number")
        String name,

        // Refuses an empty text. Otherwise the link would have no end, and the user would not know.
        @JsonFormat(lenient = OptBoolean.FALSE) Instant expiresAt) {

    CreateLinkRequest {
        targetUrl = UserInput.removeSpacesAround(targetUrl);

        if (name != null) {
            name = UserInput.removeSpacesAround(name).toLowerCase(Locale.ROOT);
        }
    }

    /** Leaves the address out, because it can contain a secret, and this could appear in the logs. */
    @Override
    public String toString() {
        return "CreateLinkRequest[hidden]";
    }
}
