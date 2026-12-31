package com.veryplace.feedback.internal.reports;

import com.veryplace.common.ValidEmail;
import com.veryplace.feedback.ReportReason;
import com.veryplace.sharing.SharedItemKind;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * @param details always needed, because the admin cannot see the thing
 * @param email only when the person wants an answer
 */
record ThingReportRequest(
        @Schema(description = "COLLECTION, NOTE or FILE.") @NotNull
        SharedItemKind kind,

        @NotNull UUID itemId,

        @NotNull ReportReason reason,

        @Size(max = 2_000, message = "can have up to 2,000 characters")
        String details,

        @ValidEmail String email) {

    ThingReportRequest {
        details = ReportRequest.cleanDetails(details);
        email = ReportRequest.cleanEmail(email);
    }

    /** Leaves everything out, because this could appear in the logs. */
    @Override
    public String toString() {
        return "ThingReportRequest[hidden]";
    }
}
