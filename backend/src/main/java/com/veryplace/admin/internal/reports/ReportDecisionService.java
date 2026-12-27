package com.veryplace.admin.internal.reports;

import com.veryplace.account.AccountBlockReason;
import com.veryplace.admin.internal.history.AdminAction;
import com.veryplace.admin.internal.history.AdminActionKind;
import com.veryplace.admin.internal.history.AdminHistory;
import com.veryplace.feedback.CaseDecision;
import com.veryplace.feedback.ReportCaseDetails;
import com.veryplace.feedback.ReportCases;
import com.veryplace.sharing.BlockReason;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Decides about a reported item, and saves it in the history of the admin. */
@Service
@RequiredArgsConstructor
class ReportDecisionService {

    private final ReportCases cases;
    private final AdminHistory history;

    @Transactional
    public ReportCaseDetails decide(UUID adminId, UUID caseId, CaseDecision decision, BlockReason reason) {
        ReportCaseDetails decided = cases.decide(adminId, caseId, decision, reason);

        history.record(AdminAction.aboutReport(
                adminId,
                nameInTheHistory(decision),
                decided.owner() == null ? null : decided.owner().id(),
                toAccountReason(reason),
                caseId));

        return decided;
    }

    private static AdminActionKind nameInTheHistory(CaseDecision decision) {
        return switch (decision) {
            case TURNED_OFF -> AdminActionKind.ITEM_TURNED_OFF;
            case TURNED_ON -> AdminActionKind.ITEM_TURNED_ON;
            case NOTHING_WRONG, ITEM_GONE -> AdminActionKind.REPORT_CLOSED;
        };
    }

    /** The history has one list of reasons, for items and for accounts. */
    private static AccountBlockReason toAccountReason(BlockReason reason) {
        return switch (reason) {
            case null -> null;
            case SPAM -> AccountBlockReason.SPAM;
            case PHISHING -> AccountBlockReason.PHISHING;
            case HARMFUL -> AccountBlockReason.HARMFUL;
            case DANGEROUS_WEBSITE -> throw new IllegalArgumentException("Only the automatic check uses this reason");
        };
    }
}
