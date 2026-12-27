package com.veryplace.feedback.internal.reports;

import com.veryplace.common.UserInput;
import com.veryplace.common.ValidEmail;
import com.veryplace.feedback.internal.persistence.ReportReason;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Locale;

/**
 * @param details needed for the reason OTHER
 * @param email only when the person wants an answer
 */
record ReportRequest(
        @Schema(description = "The public link without the domain.", example = "/s/raj/my-trip") @NotBlank
        String link,

        @NotNull ReportReason reason,

        @Size(max = 2_000, message = "can have up to 2,000 characters")
        String details,

        @ValidEmail String email) {

    ReportRequest {
        link = onlyThePath(UserInput.onOneLine(link));
        details = emptyToNull(UserInput.removeSpacesAround(UserInput.removeBrokenCharacters(details)));
        email = UserInput.onOneLine(email);
    }

    /** The key of a secret comes after "#", and we must never have it. */
    private static String onlyThePath(String link) {
        return link == null ? null : link.split("[?#]", 2)[0].toLowerCase(Locale.ROOT);
    }

    private static String emptyToNull(String text) {
        return text == null || text.isEmpty() ? null : text;
    }

    /** Leaves everything out, because this could appear in the logs. */
    @Override
    public String toString() {
        return "ReportRequest[hidden]";
    }
}
