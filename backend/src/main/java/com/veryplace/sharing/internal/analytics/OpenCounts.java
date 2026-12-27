package com.veryplace.sharing.internal.analytics;

import com.veryplace.sharing.AnalyticsResponse;
import com.veryplace.sharing.AnalyticsResponse.DayOpensResponse;
import com.veryplace.sharing.AnalyticsResponse.DeviceOpensResponse;
import com.veryplace.sharing.AnalyticsResponse.WebsiteOpensResponse;
import com.veryplace.sharing.Visitor;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

    private static final int SHOWN_WEBSITES = 10;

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

    /**
     * The numbers of the last days. Check first that the item belongs to the user.
     *
     * @param days how many, together with today
     * @param timeZone decides when a day starts
     */
    public AnalyticsResponse find(UUID itemId, int days, ZoneId timeZone) {
        LocalDate today = LocalDate.now(timeZone);
        LocalDate firstDay = today.minusDays(days - 1);
        Timestamp start = startOf(firstDay, timeZone);
        Timestamp end = startOf(today.plusDays(1), timeZone);

        Map<LocalDate, Long> opensByDay = findOpensByDay(itemId, start, end, timeZone);
        long opens = opensByDay.values().stream().mapToLong(Long::longValue).sum();

        List<DayOpensResponse> everyDay = firstDay.datesUntil(today.plusDays(1))
                .map(date -> new DayOpensResponse(date, opensByDay.getOrDefault(date, 0L)))
                .toList();

        List<WebsiteOpensResponse> websites = jdbc.sql("""
                        SELECT nullif(website, '') AS website, sum(opens) AS opens
                        FROM open_counts
                        WHERE shared_item_id = ? AND starts_at >= ? AND starts_at < ?
                        GROUP BY website
                        ORDER BY sum(opens) DESC, website
                        LIMIT ?
                        """)
                .params(itemId, start, end, SHOWN_WEBSITES)
                .query(WebsiteOpensResponse.class)
                .list();

        List<DeviceOpensResponse> devices = jdbc.sql("""
                        SELECT device, sum(opens) AS opens
                        FROM open_counts
                        WHERE shared_item_id = ? AND starts_at >= ? AND starts_at < ?
                        GROUP BY device
                        ORDER BY sum(opens) DESC, device
                        """)
                .params(itemId, start, end)
                .query(DeviceOpensResponse.class)
                .list();

        return new AnalyticsResponse(opens, everyDay, websites, devices);
    }

    /** The opens of everything that people share. */
    long countAll(Instant since) {
        return jdbc.sql("SELECT COALESCE(sum(opens), 0) FROM open_counts WHERE starts_at >= ?")
                .param(Timestamp.from(since))
                .query(Long.class)
                .single();
    }

    /** The opens of everything that one user shares. */
    long countAllOf(UUID accountId, Instant since) {
        return jdbc.sql("""
                        SELECT COALESCE(sum(c.opens), 0)
                        FROM open_counts c JOIN shared_items i ON i.id = c.shared_item_id
                        WHERE i.account_id = ? AND c.starts_at >= ?
                        """)
                .params(accountId, Timestamp.from(since))
                .query(Long.class)
                .single();
    }

    /** Runs in every copy of the backend. The total of an item stays, because it is not here. */
    @Scheduled(initialDelay = 1, fixedDelay = 60, timeUnit = TimeUnit.MINUTES)
    public void deleteOld() {
        jdbc.sql("DELETE FROM open_counts WHERE starts_at < ?")
                .param(Timestamp.from(Instant.now().minus(KEPT_FOR)))
                .update();
    }

    /** Java finds the day of each number, because it knows every time zone that a browser can send. */
    private Map<LocalDate, Long> findOpensByDay(UUID itemId, Timestamp start, Timestamp end, ZoneId timeZone) {
        Map<LocalDate, Long> opensByDay = new HashMap<>();

        jdbc.sql("""
                        SELECT starts_at, sum(opens) AS opens
                        FROM open_counts
                        WHERE shared_item_id = ? AND starts_at >= ? AND starts_at < ?
                        GROUP BY starts_at
                        """).params(itemId, start, end).query(row -> {
            Instant startsAt = row.getTimestamp("starts_at").toInstant();

            opensByDay.merge(LocalDate.ofInstant(startsAt, timeZone), row.getLong("opens"), Long::sum);
        });

        return opensByDay;
    }

    private static Timestamp startOf(LocalDate day, ZoneId timeZone) {
        return Timestamp.from(day.atStartOfDay(timeZone).toInstant());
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
