package com.veryplace.feedback.internal.persistence;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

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

    @Modifying
    @Query("DELETE FROM ReportEntity r WHERE r.createdAt < :time")
    void deleteOlderThan(Instant time);
}
