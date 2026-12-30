package com.veryplace.sharing;

import com.veryplace.common.ValidPassword;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;
import java.util.Optional;

/**
 * A field that the request does not have stays the same. {@code null} removes the name or the rule. In Java, the first
 * one is {@code null} and the second one is an empty {@link Optional}.
 *
 * @param turnedOff true stops the link, and false starts it again
 * @param visitorsCanEdit true lets everybody edit who has the link and a login. Only for notes and collections
 */
public record UpdateShareRequest(
        @Schema(nullable = true)
        Optional<@Pattern(regexp = ShareName.FORMAT, message = ShareName.FORMAT_MESSAGE) String> name,

        @Schema(nullable = true) Optional<Instant> opensAt,
        @Schema(nullable = true) Optional<Instant> expiresAt,
        @Schema(nullable = true) Optional<@ValidPassword(optional = true) String> password,
        @Schema(nullable = true) Optional<Integer> maxOpens,
        Boolean turnedOff,
        Boolean visitorsCanEdit) {

    public UpdateShareRequest {
        if (name != null) {
            name = name.map(ShareName::clean);
        }
    }

    public RuleChanges toRuleChanges() {
        return new RuleChanges(name, opensAt, expiresAt, password, maxOpens, turnedOff, visitorsCanEdit, null);
    }

    /** Leaves out the password, because this could appear in the logs. */
    @Override
    public String toString() {
        return "UpdateShareRequest[hidden]";
    }
}
