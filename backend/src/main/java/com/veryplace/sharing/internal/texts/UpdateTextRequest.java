package com.veryplace.sharing.internal.texts;

import com.veryplace.common.UserInput;
import com.veryplace.common.ValidPassword;
import com.veryplace.sharing.RuleChanges;
import com.veryplace.sharing.ShareName;
import com.veryplace.sharing.internal.persistence.TextFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Optional;

/**
 * A field that the request does not have stays the same. {@code null} removes the title, the name or the rule. In Java,
 * the first one is {@code null} and the second one is an empty {@link Optional}.
 *
 * @param turnedOff true stops the link, and false starts it again
 */
record UpdateTextRequest(
        @Schema(nullable = true)
        Optional<@Size(max = TextRules.MAX_TITLE, message = TextRules.TITLE_MESSAGE) String> title,

        // Like @NotBlank, but the field may be missing. JavaScript understands it too, because it is in the API
        // contract.
        @Pattern(regexp = "[\\s\\S]*\\S[\\s\\S]*", message = "must not be blank")
        @Size(max = TextRules.MAX_CONTENT, message = TextRules.CONTENT_MESSAGE)
        String content,

        TextFormat format,

        @Schema(nullable = true)
        Optional<@Pattern(regexp = ShareName.FORMAT, message = ShareName.FORMAT_MESSAGE) String> name,

        @Schema(nullable = true) Optional<Instant> opensAt,
        @Schema(nullable = true) Optional<Instant> expiresAt,
        @Schema(nullable = true) Optional<@ValidPassword(optional = true) String> password,
        @Schema(nullable = true) Optional<Integer> maxOpens,
        Boolean turnedOff) {

    UpdateTextRequest {
        content = TextRules.cleanContent(content);

        if (title != null) {
            title = title.map(UserInput::onOneLine);
        }

        if (name != null) {
            name = name.map(ShareName::clean);
        }
    }

    RuleChanges toRuleChanges() {
        return new RuleChanges(name, opensAt, expiresAt, password, maxOpens, turnedOff, null, null);
    }

    /** Leaves out the password and the text, because this could appear in the logs. */
    @Override
    public String toString() {
        return "UpdateTextRequest[hidden]";
    }
}
