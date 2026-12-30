package com.veryplace.admin.internal.numbers;

import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class DailyNumbersRepository {

    private final JdbcClient jdbc;

    List<DayNumbersResponse> findSince(LocalDate firstDay) {
        return jdbc.sql("""
                        SELECT day, new_users, started_users, returned_users, new_items, opens, traffic_bytes, storage_bytes,
                            database_bytes, visits, active_users, new_collections, new_notes, new_files, new_tasks, new_bookmarks
                        FROM daily_numbers
                        WHERE day >= ?
                        """).param(firstDay).query(DayNumbersResponse.class).list();
    }

    /** Another copy of the backend may have saved the same day a moment ago. */
    void save(DayNumbersResponse numbers) {
        jdbc.sql("""
                        INSERT INTO daily_numbers (
                            day, new_users, started_users, returned_users, new_items, opens, traffic_bytes, storage_bytes,
                            database_bytes, visits, active_users, new_collections, new_notes, new_files, new_tasks, new_bookmarks
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON CONFLICT DO NOTHING
                        """)
                .params(
                        numbers.day(),
                        numbers.newUsers(),
                        numbers.startedUsers(),
                        numbers.returnedUsers(),
                        numbers.newItems(),
                        numbers.opens(),
                        numbers.trafficBytes(),
                        numbers.storageBytes(),
                        numbers.databaseBytes(),
                        numbers.visits(),
                        numbers.activeUsers(),
                        numbers.newCollections(),
                        numbers.newNotes(),
                        numbers.newFiles(),
                        numbers.newTasks(),
                        numbers.newBookmarks())
                .update();
    }

    /** We know these two some days later than the others. */
    void saveWhoStayed(LocalDate day, Long startedUsers, Long returnedUsers) {
        jdbc.sql("UPDATE daily_numbers SET started_users = ?, returned_users = ? WHERE day = ?")
                .params(startedUsers, returnedUsers, day)
                .update();
    }
}
