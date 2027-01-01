package com.veryplace.sharing.internal.guests;

import com.veryplace.common.UserInput;
import com.veryplace.sharing.ShareName;
import com.veryplace.sharing.internal.persistence.TextFormat;
import com.veryplace.sharing.internal.texts.TextRules;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * @param title visitors see it above the text
 * @param name the end of the link, such as "my-guide". Without it, the link gets only a code
 */
record CreateGuestTextRequest(
        @Size(max = TextRules.MAX_TITLE, message = TextRules.TITLE_MESSAGE)
        String title,

        @NotBlank @Size(max = MAX_CONTENT, message = "must have at most 10,000 characters without an account")
        String content,

        @Schema(description = "Without it, the text is PLAIN.")
        TextFormat format,

        @Pattern(regexp = ShareName.FORMAT, message = ShareName.FORMAT_MESSAGE)
        String name,

        @NeedsAccount @Schema(hidden = true) Object expiresAt,
        @NeedsAccount @Schema(hidden = true) Object password,
        @NeedsAccount @Schema(hidden = true) Object maxOpens) {

    /** Ten times less than with an account. */
    private static final int MAX_CONTENT = 10_000;

    CreateGuestTextRequest {
        title = UserInput.onOneLine(title);
        content = TextRules.cleanContent(content);
        format = format == null ? TextFormat.PLAIN : format;

        if (name != null) {
            name = ShareName.clean(name);
        }
    }

    /** Leaves out the text, because this could appear in the logs. */
    @Override
    public String toString() {
        return "CreateGuestTextRequest[hidden]";
    }
}
