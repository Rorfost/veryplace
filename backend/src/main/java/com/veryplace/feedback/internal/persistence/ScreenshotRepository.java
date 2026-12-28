package com.veryplace.feedback.internal.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

public interface ScreenshotRepository extends JpaRepository<ScreenshotEntity, UUID> {

    /** The oldest screenshots that are too old, or that no message uses. */
    @NativeQuery("""
            SELECT s.id FROM feedback_screenshots s
            WHERE s.created_at < :usedBefore
                OR (s.created_at < :unusedBefore
                    AND NOT EXISTS (SELECT FROM feedback f WHERE f.screenshot_id = s.id))
            ORDER BY s.created_at LIMIT :max
            """)
    List<UUID> findDue(Instant usedBefore, Instant unusedBefore, int max);

    @Query("SELECT COALESCE(SUM(s.sizeBytes), 0) FROM ScreenshotEntity s")
    long countBytes();
}
