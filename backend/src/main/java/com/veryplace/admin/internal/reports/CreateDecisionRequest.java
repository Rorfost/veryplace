package com.veryplace.admin.internal.reports;

import com.veryplace.feedback.CaseDecision;
import com.veryplace.sharing.BlockReason;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** @param reason only for TURNED_OFF */
record CreateDecisionRequest(
        @NotNull CaseDecision decision,

        @Schema(description = "Only for TURNED_OFF: SPAM, PHISHING or HARMFUL.")
        BlockReason reason) {}
