package com.veryplace.sharing.internal.analytics;

import com.veryplace.sharing.Visitor;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * How often people opened a shared item, for its owner. We save only numbers, and nothing about one visitor.
 *
 * <p>The numbers belong to 15 minutes each. The days of every time zone start at one of these moments, so the owner can
 * see the days of the own time zone.
 */
@Component
@RequiredArgsConstructor
public class OpenCounts {

    /** Anyone can send made-up websites. The limit stops someone who wants to fill our database with them. */
    private static final int MAX_WEBSITES = 20;

    private static final String UNKNOWN_WEBSITE = "";

    /** One year. The extra day is for owners whose day started before ours. */
    private static final Duration KEPT_FOR = Duration.ofDays(366);

    private final JdbcClient jdbc;

    /** Call it in the transaction that counts the open, so the total and these numbers always fit together. */
    public void add(UUID itemId, Visitor visitor) {
        String website = visitor.website();

        if (website == null || isOneWebsiteTooMany(itemId, website)) {
            website = UNKNOWN_WEBSITE;
        }

        jdbc.sql("""
                        INSERT INTO open_counts (shared_item_id, starts_at, website, device, opens)
                        VALUES (:itemId, date_bin('15 minutes', now(), 'epoch'), :website, :device, 1)
                        ON CONFLICT (shared_item_id, starts_at, website, device)
                            DO UPDATE SET opens = open_counts.opens + 1
                        """)
                .param("itemId", itemId)
                .param("website", website)
                .param("device", visitor.device().name())
                .update();
    }

    /** Runs in every copy of the backend. The total of an item stays, because it is not here. */
    @Scheduled(initialDelay = 1, fixedDelay = 60, timeUnit = TimeUnit.MINUTES)
    public void deleteOld() {
        jdbc.sql("DELETE FROM open_counts WHERE starts_at < ?")
                .param(Timestamp.from(Instant.now().minus(KEPT_FOR)))
                .update();
    }

    private boolean isOneWebsiteTooMany(UUID itemId, String website) {
        return jdbc.sql("""
                        SELECT count(DISTINCT website) >= :max AND NOT bool_or(website = :website)
                        FROM open_counts
                        WHERE shared_item_id = :itemId AND starts_at = date_bin('15 minutes', now(), 'epoch')
                        """)
                .param("max", MAX_WEBSITES)
                .param("website", website)
                .param("itemId", itemId)
                .query(Boolean.class)
                .single();
    }
}
