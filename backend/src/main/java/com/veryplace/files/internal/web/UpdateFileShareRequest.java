package com.veryplace.files.internal.web;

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
 * @param turnedOff true stops the link, and false starts it again
 */
record UpdateFileShareRequest(
        @Schema(nullable = true)
        Optional<@Pattern(regexp = ShareName.FORMAT, message = ShareName.FORMAT_MESSAGE) String> name,

        @Schema(nullable = true) Optional<Instant> expiresAt,
        @Schema(nullable = true) Optional<@ValidPassword(optional = true) String> password,
        @Schema(nullable = true) Optional<Integer> maxOpens,
        Boolean turnedOff) {

    UpdateFileShareRequest {
        if (name != null) {
            name = name.map(ShareName::clean);
        }
    }

    RuleChanges toRuleChanges() {
        return new RuleChanges(name, expiresAt, password, maxOpens, turnedOff);
    }

    /** Leaves out the password, because this could appear in the logs. */
    @Override
    public String toString() {
        return "UpdateFileShareRequest[hidden]";
    }
}
