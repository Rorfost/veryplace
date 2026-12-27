package com.veryplace.feedback.internal.reports;

import com.veryplace.account.AccountService;
import com.veryplace.feedback.CaseDecision;
import com.veryplace.feedback.ContentReport;
import com.veryplace.feedback.ContentReportPage;
import com.veryplace.feedback.ReportCase;
import com.veryplace.feedback.ReportCaseDetails;
import com.veryplace.feedback.ReportCasePage;
import com.veryplace.feedback.ReportCases;
import com.veryplace.feedback.WorkStatus;
import com.veryplace.feedback.errors.BlockReasonNeededException;
import com.veryplace.feedback.errors.ReportCaseChangedException;
import com.veryplace.feedback.errors.ReportCaseNotFoundException;
import com.veryplace.feedback.internal.persistence.ReasonOfCase;
import com.veryplace.feedback.internal.persistence.ReportCaseEntity;
import com.veryplace.feedback.internal.persistence.ReportCaseRepository;
import com.veryplace.feedback.internal.persistence.ReportDecisionEntity;
import com.veryplace.feedback.internal.persistence.ReportDecisionRepository;
import com.veryplace.feedback.internal.persistence.ReportEntity;
import com.veryplace.feedback.internal.persistence.ReportRepository;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.ReportedItem;
import com.veryplace.sharing.ReportedItems;
import com.veryplace.sharing.SharingService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultReportCases implements ReportCases {

    private static final int PAGE_SIZE = 20;

    /** An owner can change a link again and again. The newest websites say enough. */
    private static final Limit WEBSITES = Limit.of(10);

    private final ReportCaseRepository cases;
    private final ReportRepository reports;
    private final ReportDecisionRepository decisions;
    private final ReportedItems items;
    private final SharingService sharing;
    private final AccountService accounts;
    private final ApplicationEventPublisher events;

    @Override
    @Transactional(readOnly = true)
    public ReportCasePage findPage(WorkStatus status, UUID cursor) {
        // One more than we show, so we know if there is another page.
        Limit limit = Limit.of(PAGE_SIZE + 1);

        List<ReportCaseEntity> found =
                cursor == null ? cases.findNewest(status, limit) : cases.findOlderThan(status, cursor, limit);

        return toPage(found);
    }

    @Override
    @Transactional(readOnly = true)
    public ReportCasePage findPageOf(UUID ownerId, UUID cursor) {
        Limit limit = Limit.of(PAGE_SIZE + 1);

        List<ReportCaseEntity> found =
                cursor == null ? cases.findNewestOf(ownerId, limit) : cases.findOlderThanOf(ownerId, cursor, limit);

        return toPage(found);
    }

    /** @param found one more than we show, when there is another page */
    private ReportCasePage toPage(List<ReportCaseEntity> found) {
        List<ReportCase> page = describeAll(found.stream().limit(PAGE_SIZE).toList());
        UUID nextCursor = found.size() > PAGE_SIZE ? page.getLast().id() : null;

        return new ReportCasePage(page, nextCursor);
    }

    @Override
    @Transactional(readOnly = true)
    public ReportCaseDetails find(UUID caseId) {
        return cases.findById(caseId).map(this::describe).orElseThrow(ReportCaseNotFoundException::new);
    }

    @Override
    @Transactional(readOnly = true)
    public ContentReportPage findReports(UUID caseId, UUID cursor) {
        if (!cases.existsById(caseId)) {
            throw new ReportCaseNotFoundException();
        }

        Limit limit = Limit.of(PAGE_SIZE + 1);

        List<ReportEntity> found =
                cursor == null ? reports.findNewest(caseId, limit) : reports.findOlderThan(caseId, cursor, limit);

        List<ContentReport> page = found.stream()
                .limit(PAGE_SIZE)
                .map(DefaultReportCases::describe)
                .toList();
        UUID nextCursor = found.size() > PAGE_SIZE ? page.getLast().id() : null;

        return new ContentReportPage(page, nextCursor);
    }

    @Override
    @Transactional
    public ReportCaseDetails changeProgress(UUID caseId, boolean inProgress) {
        ReportCaseEntity reportCase = findAndLock(caseId);

        if (reportCase.getStatus() == WorkStatus.RESOLVED) {
            throw new ReportCaseChangedException();
        }

        reportCase.changeStatus(inProgress ? WorkStatus.IN_PROGRESS : WorkStatus.NEW);

        return describe(reportCase);
    }

    @Override
    @Transactional
    public ReportCaseDetails decide(UUID adminId, UUID caseId, CaseDecision decision, BlockReason reason) {
        checkReason(decision, reason);

        ReportCaseEntity reportCase = findAndLock(caseId);
        UUID itemId = reportCase.getSharedItemId();

        if (!PossibleDecisions.find(reportCase.getStatus(), items.find(itemId)).contains(decision)) {
            throw new ReportCaseChangedException();
        }

        switch (decision) {
            case TURNED_OFF -> sharing.block(itemId, reason);
            case TURNED_ON -> sharing.unblock(itemId);
            case NOTHING_WRONG, ITEM_GONE -> {}
        }

        ReportDecisionEntity saved = decisions.save(new ReportDecisionEntity(caseId, decision, reason, adminId));
        reportCase.changeStatus(WorkStatus.RESOLVED);
        // The admin was faster than the email to the team.
        reports.markCaseAsTold(caseId, Instant.now());
        events.publishEvent(new CaseDecided(saved.getId()));

        return describe(reportCase);
    }

    private static void checkReason(CaseDecision decision, BlockReason reason) {
        // Only the automatic check sets this one, and it would also remove the block again.
        boolean canAPersonChooseIt = reason != null && reason != BlockReason.DANGEROUS_WEBSITE;
        boolean isRight = decision == CaseDecision.TURNED_OFF ? canAPersonChooseIt : reason == null;

        if (!isRight) {
            throw new BlockReasonNeededException();
        }
    }

    private ReportCaseEntity findAndLock(UUID caseId) {
        return cases.findAndLockById(caseId).orElseThrow(ReportCaseNotFoundException::new);
    }

    /** Asks for the reasons of all cases only one time. */
    private List<ReportCase> describeAll(List<ReportCaseEntity> found) {
        List<ReasonOfCase> reasons =
                reports.countReasons(found.stream().map(ReportCaseEntity::getId).toList());

        return found.stream()
                .map(reportCase -> new ReportCase(
                        reportCase.getId(),
                        reportCase.getStatus(),
                        reportCase.getItemKind(),
                        reportCase.getLink(),
                        reasonsOf(reportCase, reasons),
                        reportCase.getLastReportAt()))
                .toList();
    }

    private static List<ReportCase.ReasonCount> reasonsOf(ReportCaseEntity reportCase, List<ReasonOfCase> reasons) {
        return reasons.stream()
                .filter(reason -> reason.caseId().equals(reportCase.getId()))
                .map(reason -> new ReportCase.ReasonCount(reason.reason(), reason.reports()))
                .toList();
    }

    private ReportCaseDetails describe(ReportCaseEntity reportCase) {
        var item = items.find(reportCase.getSharedItemId());

        // Something from a guest may belong to an account by now.
        UUID ownerId = item.map(ReportedItem::ownerId).orElse(reportCase.getItemOwnerId());

        return new ReportCaseDetails(
                describeAll(List.of(reportCase)).getFirst(),
                ownerId == null ? null : describeOwner(ownerId),
                item.map(DefaultReportCases::describe).orElse(null),
                reports.findWebsites(reportCase.getId(), WEBSITES),
                decisions.findAllByCaseIdOrderByIdDesc(reportCase.getId()).stream()
                        .map(DefaultReportCases::describe)
                        .toList(),
                PossibleDecisions.find(reportCase.getStatus(), item));
    }

    private ReportCaseDetails.ItemOwner describeOwner(UUID ownerId) {
        if (accounts.findById(ownerId).isEmpty()) {
            return new ReportCaseDetails.ItemOwner(null, true);
        }

        return new ReportCaseDetails.ItemOwner(accounts.findUsername(ownerId).orElse(null), false);
    }

    private static ReportCaseDetails.CurrentItem describe(ReportedItem item) {
        return new ReportCaseDetails.CurrentItem(
                item.path(),
                item.status(),
                item.blockReason(),
                item.hasPassword(),
                // The admin sees only what every visitor can see.
                item.hasPassword() ? null : item.targetUrl());
    }

    private static ReportCaseDetails.PastDecision describe(ReportDecisionEntity decision) {
        return new ReportCaseDetails.PastDecision(
                decision.getDecision(), decision.getBlockReason(), decision.getCreatedAt());
    }

    private static ContentReport describe(ReportEntity report) {
        return new ContentReport(
                report.getId(),
                report.getReason(),
                report.getDetails(),
                report.getLink(),
                report.getReporterEmail(),
                report.getCreatedAt());
    }
}
