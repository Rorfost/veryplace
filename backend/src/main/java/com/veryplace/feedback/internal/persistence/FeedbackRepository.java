package com.veryplace.feedback.internal.persistence;

import com.veryplace.feedback.FeedbackKind;
import com.veryplace.feedback.WorkStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface FeedbackRepository extends JpaRepository<FeedbackEntity, UUID> {

    Optional<FeedbackEntity> findByIdAndAccountIdAndCreatedAtAfter(UUID id, UUID accountId, Instant time);

    @Query("SELECT f FROM FeedbackEntity f WHERE f.status = :status AND f.kind IN :kinds ORDER BY f.id DESC")
    List<FeedbackEntity> findNewest(WorkStatus status, Collection<FeedbackKind> kinds, Limit limit);

    @Query("""
            SELECT f FROM FeedbackEntity f WHERE f.status = :status AND f.kind IN :kinds AND f.id < :id
            ORDER BY f.id DESC
            """)
    List<FeedbackEntity> findOlderThan(WorkStatus status, Collection<FeedbackKind> kinds, UUID id, Limit limit);

    long countByStatus(WorkStatus status);

    /** What the team got no email about, the oldest first. Without the ones that the admin already saw. */
    @Query("SELECT f.id FROM FeedbackEntity f WHERE f.teamToldAt IS NULL AND f.status = NEW ORDER BY f.id")
    List<UUID> findUntold(Limit limit);

    @Modifying
    @Transactional
    @Query("UPDATE FeedbackEntity f SET f.teamToldAt = :now WHERE f.id IN :ids")
    void markAsTold(Collection<UUID> ids, Instant now);

    @Modifying
    @Query("DELETE FROM FeedbackEntity f WHERE f.createdAt < :time")
    void deleteOlderThan(Instant time);

    /** For the export. In the order of the IDs, so an item that changes meanwhile never comes two times. */
    @Query("SELECT x FROM FeedbackEntity x WHERE x.accountId = :accountId AND x.id > :after ORDER BY x.id")
    List<FeedbackEntity> findAfter(UUID accountId, UUID after, Limit limit);
}
