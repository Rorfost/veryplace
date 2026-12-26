package com.veryplace.common.internal.jobs;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Repository;

/** Remembers who works on what, and when something that failed can have its next try. */
@Repository
@RequiredArgsConstructor
class JobTries {

    /** Longer than the longest wait. So nothing that is still due loses its number of tries. */
    private static final Duration KEPT_FOR = Duration.ofDays(7);

    private final JdbcClient jdbc;

    /**
     * Takes one thing, so nobody else works on it. The next try is already planned with this. So after a crash, the
     * thing comes back by itself.
     *
     * @return which try this is. Empty when somebody else has the thing, or when it still has to wait
     */
    Optional<Integer> take(String job, UUID itemId) {
        return jdbc.sql("""
                        INSERT INTO job_tries (job, item_id, next_try_at) VALUES (?, ?, now() + INTERVAL '5 minutes')
                        ON CONFLICT (job, item_id) DO UPDATE SET
                            tries = job_tries.tries + 1,
                            next_try_at = now() + CASE job_tries.tries
                                WHEN 1 THEN INTERVAL '15 minutes'
                                WHEN 2 THEN INTERVAL '1 hour'
                                WHEN 3 THEN INTERVAL '6 hours'
                                ELSE INTERVAL '1 day'
                            END
                        WHERE job_tries.next_try_at <= now()
                        RETURNING tries
                        """).params(job, itemId).query(Integer.class).optional();
    }

    void forget(String job, UUID itemId) {
        jdbc.sql("DELETE FROM job_tries WHERE job = ? AND item_id = ?")
                .params(job, itemId)
                .update();
    }

    /** For things that are not due anymore, such as a file that its owner took out of the trash. */
    @Scheduled(initialDelay = 1, fixedDelay = 60, timeUnit = TimeUnit.MINUTES)
    void deleteOld() {
        jdbc.sql("DELETE FROM job_tries WHERE next_try_at < ?")
                .param(Timestamp.from(Instant.now().minus(KEPT_FOR)))
                .update();
    }
}
