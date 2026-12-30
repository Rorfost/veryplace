package com.veryplace.visits.internal;

import com.veryplace.visits.VisitNumbers;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class VisitTotalsRepository {

    private final JdbcClient jdbc;

    void add(CountVisitRequest visit) {
        jdbc.sql("""
                        INSERT INTO visits (day, area, device, source, count) VALUES (?, ?, ?, ?, 1)
                        ON CONFLICT (day, area, device, source) DO UPDATE SET count = visits.count + 1
                        """)
                .params(
                        today(),
                        visit.area().name(),
                        visit.device().name(),
                        visit.source().name())
                .update();
    }

    VisitNumbers count() {
        return jdbc.sql("""
                        SELECT
                            COALESCE(sum(count) FILTER (WHERE day = :today), 0) AS today,
                            COALESCE(sum(count) FILTER (WHERE day > :today - 7), 0) AS last_seven_days,
                            COALESCE(sum(count) FILTER (WHERE day > :today - 30), 0) AS last_thirty_days,
                            COALESCE(sum(count), 0) AS "all"
                        FROM visits
                        """).param("today", today()).query(VisitNumbers.class).single();
    }

    /** {@code null} when we did not count yet on that day. */
    Long countOn(LocalDate day) {
        return jdbc.sql("""
                        SELECT CASE WHEN min(day) <= :day THEN COALESCE(sum(count) FILTER (WHERE day = :day), 0) END
                        FROM visits
                        """).param("day", day).query(Long.class).optional().orElse(null);
    }

    /** @param column one of our own names, and never something from a request */
    <T> List<T> findParts(String column, LocalDate firstDay, RowMapper<T> row) {
        return jdbc.sql(
                        "SELECT %1$s, sum(count) FROM visits WHERE day >= ? GROUP BY %1$s ORDER BY sum(count) DESC, %1$s"
                                .formatted(column))
                .param(firstDay)
                .query(row)
                .list();
    }

    private static LocalDate today() {
        return LocalDate.now(ZoneOffset.UTC);
    }
}
