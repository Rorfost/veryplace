package com.veryplace.admin.internal.overview;

import com.veryplace.account.AccountStatistics;
import com.veryplace.bookmarks.BookmarkStatistics;
import com.veryplace.collections.CollectionStatistics;
import com.veryplace.common.BackgroundJobState;
import com.veryplace.common.BackgroundJobs;
import com.veryplace.feedback.FeedbackStatistics;
import com.veryplace.files.FileStatistics;
import com.veryplace.notes.NoteStatistics;
import com.veryplace.sharing.SharingStatistics;
import com.veryplace.tasks.TaskStatistics;
import com.veryplace.visits.VisitStatistics;
import io.swagger.v3.oas.annotations.Operation;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/overview")
@RequiredArgsConstructor
@EnableConfigurationProperties(LogsProperties.class)
class OverviewController {

    private static final Duration NEW = Duration.ofDays(7);

    private final VisitStatistics visits;
    private final AccountStatistics accounts;
    private final SharingStatistics sharing;
    private final FileStatistics files;
    private final CollectionStatistics collections;
    private final NoteStatistics notes;
    private final TaskStatistics tasks;
    private final BookmarkStatistics bookmarks;
    private final FeedbackStatistics feedback;
    private final BackgroundJobs jobs;
    private final LogsProperties logs;

    @Operation(
            summary = "Show the numbers of the whole app",
            description = "New users, new items and new opens are from the last 7 days.")
    @GetMapping
    OverviewResponse showOverview() {
        Instant since = Instant.now().minus(NEW);
        String logsAddress = logs.logsAddress().isEmpty() ? null : logs.logsAddress();

        return new OverviewResponse(
                visits.count(),
                accounts.count(since),
                sharing.count(since),
                files.count(),
                collections.count(),
                notes.count(),
                tasks.count(),
                bookmarks.count(),
                feedback.count(),
                jobs.findAll().stream().filter(BackgroundJobState::hasProblem).count(),
                logsAddress);
    }
}
