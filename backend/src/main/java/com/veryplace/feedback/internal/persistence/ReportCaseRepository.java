package com.veryplace.feedback.internal.persistence;

import com.veryplace.feedback.ReportedKind;
import com.veryplace.feedback.WorkStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

public interface ReportCaseRepository extends JpaRepository<ReportCaseEntity, UUID> {

    /** Two people can report the same item at the same moment, and it still gets only one case. */
    @Modifying
    @NativeQuery("""
            INSERT INTO report_cases (id, shared_item_id, item_owner_id, item_kind, link, status, last_report_at)
            VALUES (uuidv7(), :itemId, :ownerId, :kind, :link, 'NEW', now())
            ON CONFLICT (shared_item_id) DO NOTHING
            """)
    void createIfMissing(UUID itemId, UUID ownerId, String kind, String link);

    /**
     * The same for something that a person with access reported, and for a profile.
     *
     * @param link only for a profile
     */
    @Modifying
    @NativeQuery("""
            INSERT INTO report_cases (id, thing_id, item_owner_id, item_kind, link, status, last_report_at)
            VALUES (uuidv7(), :thingId, :ownerId, :kind, CAST(:link AS text), 'NEW', now())
            ON CONFLICT (item_kind, thing_id) DO NOTHING
            """)
    void createForThingIfMissing(UUID thingId, UUID ownerId, String kind, String link);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM ReportCaseEntity c WHERE c.itemKind = :kind AND c.thingId = :thingId")
    ReportCaseEntity findAndLockByThing(ReportedKind kind, UUID thingId);

    /** A new report and a decision of the admin wait for each other. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM ReportCaseEntity c WHERE c.sharedItemId = :itemId")
    ReportCaseEntity findAndLockByItem(UUID itemId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM ReportCaseEntity c WHERE c.id = :id")
    Optional<ReportCaseEntity> findAndLockById(UUID id);

    @Query("SELECT c FROM ReportCaseEntity c WHERE c.status = :status ORDER BY c.lastReportAt DESC, c.id DESC")
    List<ReportCaseEntity> findNewest(WorkStatus status, Limit limit);

    @Query("""
            SELECT c FROM ReportCaseEntity c, ReportCaseEntity last
            WHERE last.id = :lastId AND c.status = :status
                AND (c.lastReportAt < last.lastReportAt OR (c.lastReportAt = last.lastReportAt AND c.id < last.id))
            ORDER BY c.lastReportAt DESC, c.id DESC
            """)
    List<ReportCaseEntity> findOlderThan(WorkStatus status, UUID lastId, Limit limit);

    /** Everything that people reported of one user. A new report moves a case to the top. */
    @Query("SELECT c FROM ReportCaseEntity c WHERE c.itemOwnerId = :ownerId ORDER BY c.lastReportAt DESC, c.id DESC")
    List<ReportCaseEntity> findNewestOf(UUID ownerId, Limit limit);

    @Query("""
            SELECT c FROM ReportCaseEntity c, ReportCaseEntity last
            WHERE last.id = :lastId AND c.itemOwnerId = :ownerId
                AND (c.lastReportAt < last.lastReportAt OR (c.lastReportAt = last.lastReportAt AND c.id < last.id))
            ORDER BY c.lastReportAt DESC, c.id DESC
            """)
    List<ReportCaseEntity> findOlderThanOf(UUID ownerId, UUID lastId, Limit limit);

    long countByStatus(WorkStatus status);

    /** The database deletes the decisions together with the case. */
    @Modifying
    @Query("DELETE FROM ReportCaseEntity c WHERE c.lastReportAt < :time")
    void deleteOlderThan(Instant time);
}
