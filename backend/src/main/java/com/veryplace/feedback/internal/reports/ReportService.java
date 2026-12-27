package com.veryplace.feedback.internal.reports;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.feedback.internal.persistence.ReportEntity;
import com.veryplace.feedback.internal.persistence.ReportReason;
import com.veryplace.feedback.internal.persistence.ReportRepository;
import com.veryplace.sharing.ReportedItem;
import com.veryplace.sharing.ReportedItems;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Reports about what people share. A report never stops a link by itself. Otherwise everybody could stop the links of
 * other people. Only the admin decides.
 */
@Service
@RequiredArgsConstructor
class ReportService {

    /** For one network, because we do not know who the person is. */
    private static final RateLimit PER_HOUR = new RateLimit("report-hour", 20, Duration.ofHours(1));

    private static final RateLimit PER_DAY = new RateLimit("report-day", 50, Duration.ofDays(1));

    private final ReportedItems items;
    private final ReportRepository reports;
    private final RateLimiter rateLimiter;

    /** @param reporterAddress the network address. Only for the limits, never save it with the report */
    void save(ReportRequest request, String reporterAddress) {
        if (request.reason() == ReportReason.OTHER && request.details() == null) {
            throw new ReportDetailsNeededException();
        }

        // Before the limits, so a link with a typing mistake does not count as a report.
        ReportedItem item = items.find(request.link(), reporterAddress);

        rateLimiter.check(PER_HOUR, reporterAddress);
        rateLimiter.check(PER_DAY, reporterAddress);

        reports.save(new ReportEntity(item, request.link(), request.reason(), request.details(), request.email()));
    }
}
