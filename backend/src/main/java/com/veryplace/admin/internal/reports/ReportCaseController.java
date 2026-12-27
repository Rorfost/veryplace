package com.veryplace.admin.internal.reports;

import com.veryplace.common.ApiErrors;
import com.veryplace.feedback.ContentReportPage;
import com.veryplace.feedback.ReportCaseDetails;
import com.veryplace.feedback.ReportCasePage;
import com.veryplace.feedback.ReportCases;
import com.veryplace.feedback.WorkStatus;
import com.veryplace.feedback.errors.BlockReasonNeededException;
import com.veryplace.feedback.errors.ReportCaseChangedException;
import com.veryplace.feedback.errors.ReportCaseNotFoundException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/report-cases")
@RequiredArgsConstructor
class ReportCaseController {

    private static final String CURSOR = "The \"nextCursor\" of the page before. Leave it out for the first page.";

    private final ReportCases cases;
    private final ReportDecisionService decisions;

    @Operation(
            summary = "List what people reported",
            description = "All reports about one shared item are one case. The case with the newest report is first.")
    @GetMapping
    ReportCasePage listReportCases(
            @RequestParam WorkStatus status,
            @Parameter(description = CURSOR) @RequestParam(required = false) UUID cursor) {

        return cases.findPage(status, cursor);
    }

    @Operation(
            summary = "Show one reported item",
            description = "How it was when people reported it, how it is now, and what the admin can decide. Never the"
                    + " content of a text, a secret or a file.")
    @ApiErrors(ReportCaseNotFoundException.class)
    @GetMapping("/{caseId}")
    ReportCaseDetails showReportCase(@PathVariable UUID caseId) {
        return cases.find(caseId);
    }

    @Operation(summary = "List the reports about one item", description = "The newest is first.")
    @ApiErrors(ReportCaseNotFoundException.class)
    @GetMapping("/{caseId}/reports")
    ContentReportPage listReports(
            @PathVariable UUID caseId, @Parameter(description = CURSOR) @RequestParam(required = false) UUID cursor) {

        return cases.findReports(caseId, cursor);
    }

    @Operation(
            summary = "Say if the admin works on it",
            description = "Only before a decision. A decision resolves the case, and a new report opens it again.")
    @ApiErrors({ReportCaseNotFoundException.class, ReportCaseChangedException.class})
    @PatchMapping("/{caseId}")
    ReportCaseDetails changeReportCase(@PathVariable UUID caseId, @Valid @RequestBody UpdateReportCaseRequest request) {
        return cases.changeProgress(caseId, request.inProgress());
    }

    @Operation(
            summary = "Decide about a reported item",
            description = "TURNED_OFF needs a reason, and stops the item for everybody at once. TURNED_ON undoes it."
                    + " \"possibleDecisions\" of the case says what is possible now.")
    @ApiErrors({BlockReasonNeededException.class, ReportCaseNotFoundException.class, ReportCaseChangedException.class})
    @PostMapping("/{caseId}/decisions")
    @ResponseStatus(HttpStatus.CREATED)
    ReportCaseDetails decide(
            @AuthenticationPrincipal UUID adminId,
            @PathVariable UUID caseId,
            @Valid @RequestBody CreateDecisionRequest request) {

        return decisions.decide(adminId, caseId, request.decision(), request.reason());
    }
}
