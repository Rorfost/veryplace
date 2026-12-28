package com.veryplace.feedback.internal.persistence;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface ReportRepository extends JpaRepository<ReportEntity, UUID> {

    @Query("SELECT r FROM ReportEntity r WHERE r.caseId = :caseId ORDER BY r.id DESC")
    List<ReportEntity> findNewest(UUID caseId, Limit limit);

    @Query("SELECT r FROM ReportEntity r WHERE r.caseId = :caseId AND r.id < :id ORDER BY r.id DESC")
    List<ReportEntity> findOlderThan(UUID caseId, UUID id, Limit limit);

    @Query("""
            SELECT new com.veryplace.feedback.internal.persistence.ReasonOfCase(r.caseId, r.reason, count(r))
            FROM ReportEntity r WHERE r.caseId IN :caseIds
            GROUP BY r.caseId, r.reason ORDER BY count(r) DESC, r.reason
            """)
    List<ReasonOfCase> countReasons(Collection<UUID> caseIds);

    /** Where a short link went, the newest website first. */
    @Query("""
            SELECT r.targetUrl FROM ReportEntity r WHERE r.caseId = :caseId AND r.targetUrl IS NOT NULL
            GROUP BY r.targetUrl ORDER BY max(r.createdAt) DESC
            """)
    List<String> findWebsites(UUID caseId, Limit limit);

    /** What the team does not know about yet, the oldest first. */
    @Query("SELECT r.id FROM ReportEntity r WHERE r.teamToldAt IS NULL ORDER BY r.id")
    List<UUID> findUntold(Limit limit);

    @Modifying
    @Transactional
    @Query("UPDATE ReportEntity r SET r.teamToldAt = :now WHERE r.id IN :ids")
    void markAsTold(Collection<UUID> ids, Instant now);

    @Modifying
    @Query("UPDATE ReportEntity r SET r.teamToldAt = :now WHERE r.caseId = :caseId AND r.teamToldAt IS NULL")
    void markCaseAsTold(UUID caseId, Instant now);

    /** People who wait for an email, although the admin decided. The oldest first. */
    @Query("""
            SELECT r.id FROM ReportEntity r JOIN ReportCaseEntity c ON c.id = r.caseId
            WHERE r.reporterEmail IS NOT NULL AND r.answeredAt IS NULL AND c.status = RESOLVED ORDER BY r.id
            """)
    List<UUID> findUnanswered(Limit limit);

    /**
     * All reports of one person about the same item get one answer. After it, we do not need the address any more.
     *
     * @param decidedAt a report that arrived later needs a new decision
     */
    @Modifying
    @Transactional
    @Query("""
            UPDATE ReportEntity r SET r.answeredAt = :now, r.reporterEmail = NULL
            WHERE r.caseId = :caseId AND lower(r.reporterEmail) = lower(:email) AND r.createdAt <= :decidedAt
                AND r.answeredAt IS NULL
            """)
    void markAsAnswered(UUID caseId, String email, Instant decidedAt, Instant now);

    @Modifying
    @Query("DELETE FROM ReportEntity r WHERE r.createdAt < :time")
    void deleteOlderThan(Instant time);
}
