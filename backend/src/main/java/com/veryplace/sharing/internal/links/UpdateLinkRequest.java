package com.veryplace.sharing.internal.links;

import com.veryplace.common.UserInput;
import com.veryplace.common.ValidPassword;
import com.veryplace.sharing.RuleChanges;
import com.veryplace.sharing.ShareName;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;
import java.util.Optional;

/**
 * A field that the request does not have stays the same. {@code null} removes the name or the rule. In Java, the first
 * one is {@code null} and the second one is an empty {@link Optional}.
 *
 * @param targetUrl the page that the short link opens. {@link TargetUrls} checks it
 * @param turnedOff true stops the link, and false starts it again
 */
record UpdateLinkRequest(
        String targetUrl,

        @Schema(nullable = true)
        Optional<@Pattern(regexp = ShareName.FORMAT, message = ShareName.FORMAT_MESSAGE) String> name,

        @Schema(nullable = true) Optional<Instant> opensAt,
        @Schema(nullable = true) Optional<Instant> expiresAt,
        @Schema(nullable = true) Optional<@ValidPassword(optional = true) String> password,
        @Schema(nullable = true) Optional<Integer> maxOpens,
        Boolean turnedOff) {

    UpdateLinkRequest {
        targetUrl = UserInput.removeSpacesAround(targetUrl);

        if (name != null) {
            name = name.map(ShareName::clean);
        }
    }

    RuleChanges toRuleChanges() {
        return new RuleChanges(name, opensAt, expiresAt, password, maxOpens, turnedOff, null, null);
    }

    /** Leaves out the password, and the address, which can contain a secret too. This could appear in the logs. */
    @Override
    public String toString() {
        return "UpdateLinkRequest[hidden]";
    }
}
