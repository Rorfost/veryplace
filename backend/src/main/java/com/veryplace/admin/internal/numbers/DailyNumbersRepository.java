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
                        SELECT day, new_users, new_items, opens, traffic_bytes, storage_bytes, database_bytes
                        FROM daily_numbers
                        WHERE day >= ?
                        """).param(firstDay).query(DayNumbersResponse.class).list();
    }

    /** Another copy of the backend may have saved the same day a moment ago. */
    void save(DayNumbersResponse numbers) {
        jdbc.sql("""
                        INSERT INTO daily_numbers (
                            day, new_users, new_items, opens, traffic_bytes, storage_bytes, database_bytes
                        ) VALUES (?, ?, ?, ?, ?, ?, ?)
                        ON CONFLICT DO NOTHING
                        """)
                .params(
                        numbers.day(),
                        numbers.newUsers(),
                        numbers.newItems(),
                        numbers.opens(),
                        numbers.trafficBytes(),
                        numbers.storageBytes(),
                        numbers.databaseBytes())
                .update();
    }
}
