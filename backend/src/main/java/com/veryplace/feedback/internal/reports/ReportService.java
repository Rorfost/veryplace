package com.veryplace.feedback.internal.reports;

import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.feedback.ReportReason;
import com.veryplace.feedback.internal.persistence.ReportCaseEntity;
import com.veryplace.feedback.internal.persistence.ReportCaseRepository;
import com.veryplace.feedback.internal.persistence.ReportEntity;
import com.veryplace.feedback.internal.persistence.ReportRepository;
import com.veryplace.sharing.ReportedItem;
import com.veryplace.sharing.ReportedItems;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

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
    private final ReportCaseRepository cases;
    private final ReportRepository reports;
    private final RateLimiter rateLimiter;
    private final TransactionOperations transactions;
    private final ApplicationEventPublisher events;

    /** @param reporterAddress the network address. Only for the limits, never save it with the report */
    void save(ReportRequest request, String reporterAddress) {
        if (request.reason() == ReportReason.OTHER && request.details() == null) {
            throw new ReportDetailsNeededException();
        }

        // Before the limits, so a link with a typing mistake does not count as a report.
        ReportedItem item = items.find(request.link(), reporterAddress);

        rateLimiter.check(PER_HOUR, reporterAddress);
        rateLimiter.check(PER_DAY, reporterAddress);

        transactions.executeWithoutResult(_ -> save(item, request));
    }

    private void save(ReportedItem found, ReportRequest request) {
        cases.createIfMissing(found.id(), found.ownerId(), found.kind().name(), request.link());
        ReportCaseEntity reportCase = cases.findAndLockByItem(found.id());

        // Look again after the lock. The admin may have turned it off a moment ago, and then this report must not open
        // the case again.
        ReportedItem item = items.find(found.id()).orElseThrow(SharedItemNotFoundException::new);

        if (item.status() == SharedItemStatus.BLOCKED) {
            throw new SharedItemBlockedException();
        }

        ReportEntity report = reports.save(reportCase.addReport(
                item, request.link(), new ReportEntity.Message(request.reason(), request.details(), request.email())));

        if (request.email() != null) {
            events.publishEvent(new AnswerWanted(report.getId()));
        }
    }
}
