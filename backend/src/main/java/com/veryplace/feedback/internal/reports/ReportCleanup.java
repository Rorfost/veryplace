package com.veryplace.feedback.internal.reports;

import com.veryplace.common.BackgroundJob;
import com.veryplace.feedback.internal.persistence.ReportCaseRepository;
import com.veryplace.feedback.internal.persistence.ReportRepository;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Deletes old reports, and a case together with its last report. By then, the admin has decided long ago. */
@Component
@RequiredArgsConstructor
class ReportCleanup {

    private static final Duration KEEP_REPORTS = Duration.ofDays(365);

    private final ReportCaseRepository cases;
    private final ReportRepository reports;

    @BackgroundJob("delete-old-reports")
    @Transactional
    void deleteOldReports() {
        Instant oldest = Instant.now().minus(KEEP_REPORTS);

        reports.deleteOlderThan(oldest);
        // These have no reports anymore.
        cases.deleteOlderThan(oldest);
    }
}
