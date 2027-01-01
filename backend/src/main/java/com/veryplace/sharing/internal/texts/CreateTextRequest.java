package com.veryplace.sharing.internal.texts;

import com.veryplace.common.UserInput;
import com.veryplace.common.ValidPassword;
import com.veryplace.sharing.ShareName;
import com.veryplace.sharing.internal.persistence.TextFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * @param title visitors see it above the text, after they opened it
 * @param name the end of the link, such as "my-guide". Without it, the link gets only a code
 * @param opensAt nobody can open the link before this time. Without it, the link works at once
 * @param expiresAt the link stops working at this time. Without it, the link has no end
 * @param password people need it to open the link. Without it, everyone can open the link
 * @param maxOpens the link stops working after so many opens. Without it, there is no limit
 */
record CreateTextRequest(
        @Size(max = TextRules.MAX_TITLE, message = TextRules.TITLE_MESSAGE)
        String title,

        @NotBlank @Size(max = TextRules.MAX_CONTENT, message = TextRules.CONTENT_MESSAGE)
        String content,

        @Schema(description = "Without it, the text is PLAIN.")
        TextFormat format,

        @Pattern(regexp = ShareName.FORMAT, message = ShareName.FORMAT_MESSAGE)
        String name,

        Instant opensAt,
        Instant expiresAt,
        @ValidPassword(optional = true) String password,
        Integer maxOpens) {

    CreateTextRequest {
        title = UserInput.onOneLine(title);
        content = TextRules.cleanContent(content);
        format = format == null ? TextFormat.PLAIN : format;

        if (name != null) {
            name = ShareName.clean(name);
        }
    }

    /** Leaves out the password and the text, because this could appear in the logs. */
    @Override
    public String toString() {
        return "CreateTextRequest[hidden]";
    }
}
