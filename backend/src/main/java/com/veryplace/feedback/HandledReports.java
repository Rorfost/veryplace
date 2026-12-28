package com.veryplace.feedback;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * How fast we decide about reported links.
 *
 * @param decisions how many decisions followed after a report
 * @param typicalMinutes from the first report to the decision. Half of the decisions were faster. Empty when there are
 *     none
 */
public record HandledReports(
        long decisions, @Schema(nullable = true) Long typicalMinutes) {}
