package com.veryplace.common.internal.jobs;

import com.veryplace.common.FailedEvents.GivenUpEvents;
import com.veryplace.common.FailedEvents.WaitingEvents;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Counts events that failed. Spring Modulith owns their table, so this only reads it.
 *
 * <p>Never read the column {@code serialized_event} here. It can hold an email address.
 */
@Repository
@RequiredArgsConstructor
class FailedEventCounts {

    private static final int FIRST_WAIT_SECONDS = (int) DefaultFailedEvents.FIRST_WAIT.toSeconds();

    private final JdbcClient jdbc;

    List<WaitingEvents> findWaiting() {
        return jdbc.sql("""
                        SELECT
                            -- The name without its package.
                            regexp_replace(e.event_type, '^.*[.$]', '') AS kind,
                            count(*) AS events,
                            min(e.publication_date) AS first_failed_at,
                            max(coalesce(t.tries, 0) + 1) AS tries,
                            min(coalesce(t.next_try_at, e.publication_date + make_interval(secs => :firstWait)))
                                AS next_try_at
                        FROM event_publication e
                        LEFT JOIN job_tries t ON t.item_id = e.id AND t.job = :job
                        WHERE e.status = 'FAILED'
                        GROUP BY kind
                        ORDER BY first_failed_at
                        """)
                .param("job", DefaultFailedEvents.JOB)
                .param("firstWait", FIRST_WAIT_SECONDS)
                .query(WaitingEvents.class)
                .list();
    }

    /**
     * Everything that failed can have its next try now. Only an event that had its last try a moment ago still waits,
     * for the same reason as after its first try.
     */
    void endWaits() {
        jdbc.sql("""
                        UPDATE job_tries t
                        SET next_try_at = now()
                        FROM event_publication e
                        WHERE t.job = :job
                            AND e.id = t.item_id
                            AND e.status = 'FAILED'
                            AND coalesce(e.last_resubmission_date, e.publication_date)
                                < now() - make_interval(secs => :firstWait)
                        """)
                .param("job", DefaultFailedEvents.JOB)
                .param("firstWait", FIRST_WAIT_SECONDS)
                .update();
    }

    /** Two copies of the backend can give up the same event. */
    void saveGivenUp(UUID eventId, String kind) {
        jdbc.sql("INSERT INTO given_up_events (id, kind) VALUES (?, ?) ON CONFLICT DO NOTHING")
                .params(eventId, kind)
                .update();
    }

    List<GivenUpEvents> findGivenUp() {
        return jdbc.sql("""
                        SELECT kind, count(*) AS events, max(given_up_at) AS last_given_up_at
                        FROM given_up_events
                        GROUP BY kind
                        ORDER BY last_given_up_at DESC
                        """).query(GivenUpEvents.class).list();
    }

    void deleteOldGivenUp() {
        jdbc.sql("DELETE FROM given_up_events WHERE given_up_at < now() - INTERVAL '30 days'")
                .update();
    }
}
