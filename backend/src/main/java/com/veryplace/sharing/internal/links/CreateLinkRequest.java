package com.veryplace.sharing.internal.links;

import com.veryplace.common.UserInput;
import com.veryplace.common.ValidPassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;
import java.util.Locale;

/**
 * @param targetUrl the page that the short link opens. {@link TargetUrls} checks it
 * @param name the end of the link, such as "my-trip". Without it, the link gets only a code
 * @param expiresAt the link stops working at this time. Without it, the link has no end
 * @param password people need it to open the link. Without it, everyone can open the link
 * @param maxOpens the link stops working after so many opens. Without it, there is no limit
 */
record CreateLinkRequest(
        @NotBlank String targetUrl,

        @Pattern(
                regexp = "^[a-z0-9]([a-z0-9_-]{0,48}[a-z0-9])?$",
                message = "must have 1 to 50 letters, numbers, - or _, and start and end with a letter or number")
        String name,

        Instant expiresAt,
        @ValidPassword(optional = true) String password,
        Integer maxOpens) {

    CreateLinkRequest {
        targetUrl = UserInput.removeSpacesAround(targetUrl);

        if (name != null) {
            name = UserInput.removeSpacesAround(name).toLowerCase(Locale.ROOT);
        }
    }

    /** Leaves out the password, and the address, which can contain a secret too. This could appear in the logs. */
    @Override
    public String toString() {
        return "CreateLinkRequest[hidden]";
    }
}
