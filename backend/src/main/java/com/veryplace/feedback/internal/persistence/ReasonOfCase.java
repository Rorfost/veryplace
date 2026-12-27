package com.veryplace.feedback.internal.persistence;

import com.veryplace.feedback.ReportReason;
import java.util.UUID;

/** How many reports of one case have the same reason. */
public record ReasonOfCase(UUID caseId, ReportReason reason, long reports) {}
