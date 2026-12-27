package com.veryplace.feedback.internal.persistence;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface FeedbackRepository extends JpaRepository<FeedbackEntity, UUID> {

    @Modifying
    @Query("DELETE FROM FeedbackEntity f WHERE f.createdAt < :time")
    void deleteOlderThan(Instant time);
}
