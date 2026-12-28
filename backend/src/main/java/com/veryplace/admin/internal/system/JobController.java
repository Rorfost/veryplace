package com.veryplace.admin.internal.system;

import com.veryplace.admin.internal.history.AdminActionKind;
import com.veryplace.admin.internal.history.AdminHistory;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.BackgroundJobs;
import com.veryplace.common.FailedEvents;
import io.swagger.v3.oas.annotations.Operation;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Nothing here is dangerous. A job only does earlier what it does every hour anyway, so no password is needed. */
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
class JobController {

    private final BackgroundJobs jobs;
    private final FailedEvents failedEvents;
    private final AdminHistory history;

    @Operation(
            summary = "Show how the background jobs are doing",
            description = "Also the emails that failed, with their kind and never with an address.")
    @GetMapping("/jobs")
    JobsResponse listJobs() {
        return new JobsResponse(jobs.findAll(), failedEvents.findWaiting(), failedEvents.findGivenUp());
    }

    @Operation(
            summary = "Start a background job now",
            description = "The answer does not wait for the end of the job. Everything that failed before is tried"
                    + " again too.")
    @ApiErrors(JobNotFoundException.class)
    @PostMapping("/jobs/{name}/runs")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void startJob(@AuthenticationPrincipal UUID adminId, @PathVariable String name) {
        if (!jobs.exists(name)) {
            throw new JobNotFoundException();
        }

        history.recordStarted(adminId, AdminActionKind.JOB_STARTED, name);
        jobs.start(name);
    }

    @Operation(
            summary = "Try all failed emails again",
            description = "Only an email that failed in the last two minutes still has to wait.")
    @PostMapping("/failed-events/tries")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void tryFailedEvents(@AuthenticationPrincipal UUID adminId) {
        history.recordStarted(adminId, AdminActionKind.FAILED_EVENTS_TRIED, null);
        failedEvents.tryAllAgain();
    }
}
