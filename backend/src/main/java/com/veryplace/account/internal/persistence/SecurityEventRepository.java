package com.veryplace.account.internal.persistence;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface SecurityEventRepository extends JpaRepository<SecurityEventEntity, UUID> {

    @Modifying
    @Query("DELETE FROM SecurityEventEntity e WHERE e.createdAt < :time")
    void deleteOlderThan(Instant time);
}
