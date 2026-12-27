package com.veryplace.feedback;

import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharedItemStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

/**
 * Everything that the admin needs for a decision. It never holds the content of a text, a secret or a file.
 *
 * @param owner empty when somebody without an account shared the item
 * @param item empty when the owner deleted it
 * @param reportedWebsites where a short link went when people reported it, the newest first. Empty for other kinds
 * @param decisions what the admin decided until now, the newest first
 * @param possibleDecisions what the admin can decide now
 */
public record ReportCaseDetails(
        ReportCase reportCase,
        @Schema(nullable = true) ItemOwner owner,
        @Schema(nullable = true) CurrentItem item,
        List<String> reportedWebsites,
        List<PastDecision> decisions,
        List<CaseDecision> possibleDecisions) {

    /** @param username empty when the user did not choose one yet, and after the account was deleted */
    public record ItemOwner(@Schema(nullable = true) String username, boolean isDeleted) {}

    /**
     * The item as it is now.
     *
     * @param path the link that always works, also after a new name
     * @param blockReason empty when VeryPlace did not stop it
     * @param website where a short link goes. Empty for other kinds, and when only people with the password may know it
     */
    public record CurrentItem(
            @Schema(example = "/s/k7m2xq9r") String path,
            SharedItemStatus status,
            @Schema(nullable = true) BlockReason blockReason,
            boolean hasPassword,
            @Schema(nullable = true) String website) {}

    /** @param reason only when the admin turned the item off */
    public record PastDecision(
            CaseDecision decision, @Schema(nullable = true) BlockReason reason, Instant decidedAt) {}
}
