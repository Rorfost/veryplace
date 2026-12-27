package com.veryplace.feedback;

import com.veryplace.feedback.errors.BlockReasonNeededException;
import com.veryplace.feedback.errors.ReportCaseChangedException;
import com.veryplace.feedback.errors.ReportCaseNotFoundException;
import com.veryplace.sharing.BlockReason;
import java.util.UUID;

/**
 * What people report about shared items, for the module {@code admin}. No other module may use it.
 *
 * <p>Every method with a {@code caseId} throws a {@link ReportCaseNotFoundException} when there is no such case.
 */
public interface ReportCases {

    /**
     * The case with the newest report is first.
     *
     * @param cursor the last case of the page before. {@code null} for the first page
     */
    ReportCasePage findPage(WorkStatus status, UUID cursor);

    /**
     * Everything that people reported of one user, also when it is resolved. The case with the newest report is first.
     *
     * @param cursor the last case of the page before. {@code null} for the first page
     */
    ReportCasePage findPageOf(UUID ownerId, UUID cursor);

    ReportCaseDetails find(UUID caseId);

    /**
     * The newest report is first.
     *
     * @param cursor the last report of the page before. {@code null} for the first page
     */
    ContentReportPage findReports(UUID caseId, UUID cursor);

    /**
     * Only for a case without a decision. A decision resolves it.
     *
     * @param inProgress false when it is like new again
     * @throws ReportCaseChangedException when there already is a decision
     */
    ReportCaseDetails changeProgress(UUID caseId, boolean inProgress);

    /**
     * Turns the item off or on when the decision says so, and resolves the case. A new report opens it again.
     *
     * @param reason only for {@link CaseDecision#TURNED_OFF}. It must be one that a person can choose
     * @throws BlockReasonNeededException when the reason is missing or does not fit
     * @throws ReportCaseChangedException when this decision is not possible anymore
     */
    ReportCaseDetails decide(UUID adminId, UUID caseId, CaseDecision decision, BlockReason reason);
}
