package com.veryplace.feedback.internal.persistence;

import com.veryplace.feedback.HandledReports;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

public interface ReportDecisionRepository extends JpaRepository<ReportDecisionEntity, UUID> {

    /** The newest first. */
    List<ReportDecisionEntity> findAllByCaseIdOrderByIdDesc(UUID caseId);

    /**
     * A decision answers the reports since the decision before. One without a new report, such as the correction of a
     * mistake, does not count. The same is true when the item was gone before we looked at it.
     */
    @NativeQuery("""
            SELECT count(*) AS decisions,
                (percentile_cont(0.5) WITHIN GROUP (ORDER BY waited) / 60)::bigint AS typicalMinutes
            FROM (
                SELECT extract(EPOCH FROM d.created_at - min(r.created_at)) AS waited
                FROM (
                    SELECT id, case_id, decision, created_at,
                        lag(created_at, 1, '-infinity') OVER (PARTITION BY case_id ORDER BY created_at, id) AS before
                    FROM report_decisions
                ) d
                JOIN content_reports r
                    ON r.case_id = d.case_id AND r.created_at > d.before AND r.created_at <= d.created_at
                WHERE d.created_at >= :since AND d.decision <> 'ITEM_GONE'
                GROUP BY d.id, d.created_at
            ) handled
            """)
    HandledReports countHandled(Instant since);
}
