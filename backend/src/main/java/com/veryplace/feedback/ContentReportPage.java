package com.veryplace.feedback;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/** @param nextCursor send it back to get the next page. Empty on the last page */
public record ContentReportPage(
        List<ContentReport> items, @Schema(nullable = true) UUID nextCursor) {}
