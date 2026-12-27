package com.veryplace.admin.internal.history;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface AdminActionRepository extends JpaRepository<AdminActionEntity, UUID> {

    /** The newest is first. */
    List<AdminActionEntity> findByKindInAndIdLessThanOrderByIdDesc(
            Set<AdminActionKind> kinds, UUID before, Limit limit);

    /** The same for one user. */
    List<AdminActionEntity> findByAccountIdAndKindInAndIdLessThanOrderByIdDesc(
            UUID accountId, Set<AdminActionKind> kinds, UUID before, Limit limit);

    boolean existsByAdminIdAndAccountIdAndKindAndCreatedAtAfter(
            UUID adminId, UUID accountId, AdminActionKind kind, Instant time);

    @Modifying
    @Query("DELETE FROM AdminActionEntity a WHERE a.createdAt < :time")
    void deleteOlderThan(Instant time);
}
