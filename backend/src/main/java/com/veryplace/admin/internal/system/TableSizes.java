package com.veryplace.admin.internal.system;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class TableSizes {

    private final JdbcClient jdbc;

    /** The largest is first. Only our own tables, and not the ones of PostgreSQL. */
    List<TableSize> findAll() {
        return jdbc.sql("""
                        SELECT
                            c.relname AS name,
                            -- Both are guesses. The first one is empty after a crash, the second one in a new table.
                            greatest(s.n_live_tup, c.reltuples::BIGINT, 0) AS rows,
                            pg_total_relation_size(c.oid) AS bytes
                        FROM pg_stat_user_tables s
                        JOIN pg_class c ON c.oid = s.relid
                        WHERE s.schemaname = current_schema()
                        ORDER BY bytes DESC, name
                        """).query(TableSize.class).list();
    }

    /**
     * @param rows about how many. PostgreSQL counts them now and then
     * @param bytes together with the indexes
     */
    record TableSize(String name, long rows, long bytes) {}
}
