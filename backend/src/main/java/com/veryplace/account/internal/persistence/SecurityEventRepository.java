package com.veryplace.account.internal.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface SecurityEventRepository extends JpaRepository<SecurityEventEntity, UUID> {

    @Query("SELECT e FROM SecurityEventEntity e WHERE e.accountId = :accountId ORDER BY e.id DESC")
    List<SecurityEventEntity> findNewest(UUID accountId, Limit limit);

    @Query("SELECT e FROM SecurityEventEntity e WHERE e.accountId = :accountId AND e.id < :id ORDER BY e.id DESC")
    List<SecurityEventEntity> findOlderThan(UUID accountId, UUID id, Limit limit);

    @Query("""
            SELECT max(e.createdAt) FROM SecurityEventEntity e
            WHERE e.accountId = :accountId AND e.kind IN (LOGGED_IN_WITH_PASSWORD, LOGGED_IN_WITH_GOOGLE)
            """)
    Optional<Instant> findLastLogin(UUID accountId);

    @Modifying
    @Query("DELETE FROM SecurityEventEntity e WHERE e.createdAt < :time")
    void deleteOlderThan(Instant time);
}
