package com.veryplace.account;

import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Deletes all rows of a user from tables with the column {@code account_id}. */
public abstract class TableRemover implements AccountDataRemover {

    private final JdbcClient jdbc;
    private final List<String> tables;

    protected TableRemover(JdbcClient jdbc, String... tables) {
        this.jdbc = jdbc;
        this.tables = List.of(tables);
    }

    @Override
    public void removeAll(UUID accountId) {
        for (String table : tables) {
            jdbc.sql("DELETE FROM %s WHERE account_id = ?".formatted(table))
                    .param(accountId)
                    .update();
        }
    }
}
