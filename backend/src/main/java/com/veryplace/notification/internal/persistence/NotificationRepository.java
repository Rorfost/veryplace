package com.veryplace.notification.internal.persistence;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface NotificationRepository extends JpaRepository<NotificationEntity, UUID> {

    @Modifying
    @Query("DELETE FROM NotificationEntity n WHERE n.sentAt < :time")
    void deleteOlderThan(Instant time);
}
