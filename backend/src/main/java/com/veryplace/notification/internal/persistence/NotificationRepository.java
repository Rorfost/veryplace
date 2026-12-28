package com.veryplace.notification.internal.persistence;

import com.veryplace.notification.NotificationKind;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

public interface NotificationRepository extends JpaRepository<NotificationEntity, UUID> {

    List<NotificationEntity> findAllByKindAndSourceIdIn(NotificationKind kind, Collection<UUID> sourceIds);

    /** How many emails went out to everyone. One email can be about many things. */
    @NativeQuery("SELECT count(DISTINCT (account_id, sent_at)) FROM notifications WHERE sent_at > :time")
    long countEmailsSince(Instant time);

    @NativeQuery("SELECT count(DISTINCT sent_at) FROM notifications WHERE account_id = :accountId AND sent_at > :time")
    long countEmailsSince(Instant time, UUID accountId);

    @Modifying
    @Query("DELETE FROM NotificationEntity n WHERE n.sentAt < :time")
    void deleteOlderThan(Instant time);
}
