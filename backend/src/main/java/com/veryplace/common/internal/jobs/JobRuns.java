package com.veryplace.common.internal.jobs;

import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Remembers when each job ran the last time. All copies of the backend share it. */
@Repository
@RequiredArgsConstructor
class JobRuns {

    private final JdbcClient jdbc;

    void start(String job) {
        jdbc.sql("""
                        INSERT INTO job_runs (job, started_at) VALUES (?, statement_timestamp())
                        ON CONFLICT (job) DO UPDATE SET started_at = EXCLUDED.started_at
                        """).param(job).update();
    }

    void end(String job, boolean failed) {
        jdbc.sql("""
                        UPDATE job_runs
                        SET ended_at = statement_timestamp(),
                            failed = :failed,
                            worked_at = CASE WHEN :failed THEN worked_at ELSE statement_timestamp() END
                        WHERE job = :job
                        """).param("job", job).param("failed", failed).update();
    }

    List<JobRun> findAll() {
        return jdbc.sql("SELECT job, started_at, ended_at, failed, worked_at FROM job_runs")
                .query(JobRun.class)
                .list();
    }

    /**
     * @param endedAt older than {@code startedAt} while the job works, and {@code null} during its first run
     * @param workedAt {@code null} when it never worked
     */
    record JobRun(String job, Instant startedAt, Instant endedAt, boolean failed, Instant workedAt) {

        boolean isRunning() {
            return endedAt == null || endedAt.isBefore(startedAt);
        }
    }
}
