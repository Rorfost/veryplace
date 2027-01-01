package com.veryplace.sharing.internal.guests;

import com.veryplace.common.UserInput;
import com.veryplace.sharing.ShareName;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * @param targetUrl the page that the short link opens
 * @param name the end of the link, such as "my-guide". Without it, the link gets only a code
 */
record CreateGuestLinkRequest(
        @NotBlank String targetUrl,

        @Pattern(regexp = ShareName.FORMAT, message = ShareName.FORMAT_MESSAGE)
        String name,

        @NeedsAccount @Schema(hidden = true) Object expiresAt,
        @NeedsAccount @Schema(hidden = true) Object password,
        @NeedsAccount @Schema(hidden = true) Object maxOpens) {

    CreateGuestLinkRequest {
        targetUrl = UserInput.removeSpacesAround(targetUrl);

        if (name != null) {
            name = ShareName.clean(name);
        }
    }

    /** Leaves out the address, which can contain a secret. This could appear in the logs. */
    @Override
    public String toString() {
        return "CreateGuestLinkRequest[hidden]";
    }
}
