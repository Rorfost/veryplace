package com.veryplace.common.internal.jobs;

import com.veryplace.common.BackgroundJobState.Status;
import com.veryplace.common.BackgroundJobs;
import com.veryplace.common.FailedEvents;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Tells a watching service if everything works. It can write to the team also when our own emails are the problem.
 *
 * <p>Everybody can open it, so it never says what is wrong. The admin sees that on the page for the system.
 */
@RestController
@RequestMapping("/api/v1/status")
@RequiredArgsConstructor
class AppStatusController {

    private static final Set<Status> BROKEN = Set.of(Status.FAILED, Status.LATE);

    /** A short break of another service, such as Gmail, ends by itself. */
    private static final Duration LONG_WAIT = Duration.ofHours(1);

    /** So the team hears about it, and the alert ends without a click. */
    private static final Duration NEWS = Duration.ofDays(1);

    private final BackgroundJobs jobs;
    private final FailedEvents events;
    private final JobTries tries;

    @Operation(
            summary = "See if the app works",
            description =
                    "For a service that watches the app. PROBLEM means that the admin should look at /admin/system.")
    @ApiResponse(responseCode = "200", description = "Everything works")
    @ApiResponse(responseCode = "503", description = "A job, an email or another work in the background fails")
    @GetMapping
    ResponseEntity<AppStatusResponse> findStatus() {
        return hasProblem()
                ? ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(new AppStatusResponse(AppStatus.PROBLEM))
                : ResponseEntity.ok(new AppStatusResponse(AppStatus.OK));
    }

    private boolean hasProblem() {
        Instant now = Instant.now();

        return jobs.findAll().stream().anyMatch(job -> BROKEN.contains(job.status()))
                || tries.somethingFailsAgainAndAgain()
                || events.findWaiting().stream()
                        .anyMatch(event -> event.firstFailedAt().isBefore(now.minus(LONG_WAIT)))
                || events.findGivenUp().stream()
                        .anyMatch(event -> event.lastGivenUpAt().isAfter(now.minus(NEWS)));
    }

    enum AppStatus {
        OK,
        PROBLEM
    }

    record AppStatusResponse(AppStatus status) {}
}
