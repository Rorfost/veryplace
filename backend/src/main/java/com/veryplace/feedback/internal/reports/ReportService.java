package com.veryplace.feedback.internal.reports;

import com.veryplace.collections.ReportedThings;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.feedback.ReportReason;
import com.veryplace.feedback.ReportedKind;
import com.veryplace.feedback.internal.persistence.ReportCaseEntity;
import com.veryplace.feedback.internal.persistence.ReportCaseRepository;
import com.veryplace.feedback.internal.persistence.ReportEntity;
import com.veryplace.feedback.internal.persistence.ReportRepository;
import com.veryplace.profiles.ReportedProfile;
import com.veryplace.profiles.ReportedProfiles;
import com.veryplace.sharing.ReportedItem;
import com.veryplace.sharing.ReportedItems;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import java.time.Duration;
import java.util.UUID;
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

    /** For one network, because we do not know who the person is. With a login, it is for one account. */
    private static final RateLimit PER_HOUR = new RateLimit("report-hour", 20, Duration.ofHours(1));

    private static final RateLimit PER_DAY = new RateLimit("report-day", 50, Duration.ofDays(1));

    /** What the address of a public profile starts with. Every other public link starts with "/s/". */
    private static final String PROFILE = "/u/";

    private final ReportedItems items;
    private final ReportedThings things;
    private final ReportedProfiles profiles;
    private final CaseItems caseItems;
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

        var message = new ReportEntity.Message(request.reason(), request.details(), request.email());

        if (request.link().startsWith(PROFILE)) {
            saveAboutProfile(request.link(), message, reporterAddress);
        } else {
            saveAboutLink(request.link(), message, reporterAddress);
        }
    }

    private void saveAboutLink(String link, ReportEntity.Message message, String reporterAddress) {
        // Before the limits, so a link with a typing mistake does not count as a report.
        ReportedItem item = items.find(link, reporterAddress);
        checkLimits(reporterAddress);

        transactions.executeWithoutResult(_ -> {
            cases.createIfMissing(item.id(), item.ownerId(), item.kind().name(), link);
            save(cases.findAndLockByItem(item.id()), link, message);
        });
    }

    private void saveAboutProfile(String link, ReportEntity.Message message, String reporterAddress) {
        ReportedProfile profile = profiles.find(link.substring(PROFILE.length()), reporterAddress);
        checkLimits(reporterAddress);

        UUID accountId = profile.accountId();

        transactions.executeWithoutResult(_ -> {
            cases.createForThingIfMissing(accountId, accountId, ReportedKind.PROFILE.name(), link);

            save(cases.findAndLockByThing(ReportedKind.PROFILE, accountId), link, message);
        });
    }

    /** The thing may have no public link, so only somebody who can open it can report it. */
    void saveAboutThing(UUID accountId, ThingReportRequest request) {
        // The admin cannot see the thing, so a reason alone does not help to decide.
        if (request.details() == null) {
            throw new ReportDetailsNeededException();
        }

        UUID ownerId = things.findOwner(accountId, request.kind(), request.itemId())
                .orElseThrow(SharedItemNotFoundException::new);

        checkLimits(accountId.toString());

        var message = new ReportEntity.Message(request.reason(), request.details(), request.email());

        transactions.executeWithoutResult(_ -> {
            cases.createForThingIfMissing(
                    request.itemId(), ownerId, request.kind().name(), null);
            save(cases.findAndLockByThing(ReportedKind.of(request.kind()), request.itemId()), null, message);
        });
    }

    private void checkLimits(String reporter) {
        rateLimiter.check(PER_HOUR, reporter);
        rateLimiter.check(PER_DAY, reporter);
    }

    /** @param link what the person saw. {@code null} for a thing that is reported without a link */
    private void save(ReportCaseEntity reportCase, String link, ReportEntity.Message message) {
        // Look again after the lock. The admin may have turned it off a moment ago, and then this report must not open
        // the case again.
        CaseItem item = caseItems.find(reportCase).orElseThrow(SharedItemNotFoundException::new);

        if (item.status() == SharedItemStatus.BLOCKED) {
            throw new SharedItemBlockedException();
        }

        ReportEntity report = reports.save(reportCase.addReport(item.ownerId(), item.targetUrl(), link, message));

        if (message.email() != null) {
            events.publishEvent(new AnswerWanted(report.getId()));
        }
    }
}
