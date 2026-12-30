package com.veryplace.collections.internal.web;

import com.veryplace.common.UserInput;
import com.veryplace.common.ValidPassword;
import com.veryplace.sharing.RuleChanges;
import com.veryplace.sharing.ShareName;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Optional;

/**
 * A field that the request does not have stays the same. {@code null} removes the label, the name or the rule.
 *
 * @param turnedOff true stops the link, and false starts it again
 * @param visitorsCanEdit true lets everybody edit who has the link and a login. Only for notes and collections
 */
record UpdateThingLinkRequest(
        @Schema(nullable = true)
        Optional<@Size(max = NewThingLinkRequest.LABEL_LENGTH, message = NewThingLinkRequest.LABEL_MESSAGE) String>
                label,

        @Schema(nullable = true)
        Optional<@Pattern(regexp = ShareName.FORMAT, message = ShareName.FORMAT_MESSAGE) String> name,

        @Schema(nullable = true) Optional<Instant> opensAt,
        @Schema(nullable = true) Optional<Instant> expiresAt,
        @Schema(nullable = true) Optional<@ValidPassword(optional = true) String> password,
        @Schema(nullable = true) Optional<Integer> maxOpens,
        Boolean turnedOff,
        Boolean visitorsCanEdit) {

    UpdateThingLinkRequest {
        if (label != null) {
            label = label.map(UserInput::onOneLine);
        }

        if (name != null) {
            name = name.map(ShareName::clean);
        }
    }

    RuleChanges toRuleChanges() {
        return new RuleChanges(name, opensAt, expiresAt, password, maxOpens, turnedOff, visitorsCanEdit, label);
    }

    /** Leaves out the password, because this could appear in the logs. */
    @Override
    public String toString() {
        return "UpdateThingLinkRequest[hidden]";
    }
}
