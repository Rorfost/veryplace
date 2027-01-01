package com.veryplace.sharing.internal.links;

import com.veryplace.common.UserInput;
import com.veryplace.common.ValidPassword;
import com.veryplace.sharing.ShareName;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;

/**
 * @param targetUrl the page that the short link opens. {@link TargetUrls} checks it
 * @param name the end of the link, such as "my-guide". Without it, the link gets only a code
 * @param opensAt nobody can open the link before this time. Without it, the link works at once
 * @param expiresAt the link stops working at this time. Without it, the link has no end
 * @param password people need it to open the link. Without it, everyone can open the link
 * @param maxOpens the link stops working after so many opens. Without it, there is no limit
 */
record CreateLinkRequest(
        @NotBlank String targetUrl,

        @Pattern(regexp = ShareName.FORMAT, message = ShareName.FORMAT_MESSAGE)
        String name,

        Instant opensAt,
        Instant expiresAt,
        @ValidPassword(optional = true) String password,
        Integer maxOpens) {

    CreateLinkRequest {
        targetUrl = UserInput.removeSpacesAround(targetUrl);

        if (name != null) {
            name = ShareName.clean(name);
        }
    }

    /** Leaves out the password, and the address, which can contain a secret too. This could appear in the logs. */
    @Override
    public String toString() {
        return "CreateLinkRequest[hidden]";
    }
}
