package com.veryplace.files.internal.persistence;

import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** How much content of files we moved on each day. */
@Repository
@RequiredArgsConstructor
public class FileTraffic {

    public enum UsedBy {
        OWNER,
        VISITORS
    }

    private final JdbcClient jdbc;

    public void add(UUID ownerId, UsedBy usedBy, LocalDate day, long bytes) {
        jdbc.sql("""
                        INSERT INTO file_traffic (day, account_id, used_by, bytes) VALUES (?, ?, ?, ?)
                        ON CONFLICT (day, account_id, used_by) DO UPDATE SET bytes = file_traffic.bytes + EXCLUDED.bytes
                        """).params(day, ownerId, usedBy.name(), bytes).update();
    }

    public long countBytes(UUID ownerId, UsedBy usedBy, LocalDate day) {
        return jdbc.sql("""
                        SELECT COALESCE(SUM(bytes), 0) FROM file_traffic
                        WHERE day = ? AND account_id = ? AND used_by = ?
                        """)
                .params(day, ownerId, usedBy.name())
                .query(Long.class)
                .single();
    }

    /** Of all users together. */
    public long countAllBytes(LocalDate since) {
        return jdbc.sql("SELECT COALESCE(SUM(bytes), 0) FROM file_traffic WHERE day >= ?")
                .param(since)
                .query(Long.class)
                .single();
    }

    public long countAllBytesOn(LocalDate day) {
        return jdbc.sql("SELECT COALESCE(SUM(bytes), 0) FROM file_traffic WHERE day = ?")
                .param(day)
                .query(Long.class)
                .single();
    }

    /** The files of one user, together with the downloads of visitors. */
    public long countAllBytesOf(UUID ownerId, LocalDate since) {
        return jdbc.sql("SELECT COALESCE(SUM(bytes), 0) FROM file_traffic WHERE account_id = ? AND day >= ?")
                .params(ownerId, since)
                .query(Long.class)
                .single();
    }

    public void deleteBefore(LocalDate day) {
        jdbc.sql("DELETE FROM file_traffic WHERE day < ?").param(day).update();
    }
}
