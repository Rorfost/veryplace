package com.veryplace.account;

import static java.util.stream.Collectors.toMap;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Looks in one table with the columns {@code account_id} and {@code created_at}. */
public abstract class TableFirstItems implements FirstItems {

    private final JdbcClient jdbc;
    private final String table;

    protected TableFirstItems(JdbcClient jdbc, String table) {
        this.jdbc = jdbc;
        this.table = table;
    }

    @Override
    public Map<UUID, Instant> findTimes(Collection<UUID> accountIds) {
        if (accountIds.isEmpty()) {
            return Map.of();
        }

        return jdbc
                .sql("""
                        SELECT account_id, min(created_at) AS first_at FROM %s
                        WHERE account_id IN (:accountIds)
                        GROUP BY account_id
                        """.formatted(table))
                .param("accountIds", accountIds)
                .query((row, _) -> new FirstItem(
                        row.getObject("account_id", UUID.class),
                        row.getObject("first_at", OffsetDateTime.class).toInstant()))
                .stream()
                .collect(toMap(FirstItem::accountId, FirstItem::createdAt));
    }

    private record FirstItem(UUID accountId, Instant createdAt) {}
}
