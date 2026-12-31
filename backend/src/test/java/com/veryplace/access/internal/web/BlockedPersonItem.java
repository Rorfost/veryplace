package com.veryplace.access.internal.web;

import com.veryplace.ownership.PrivateItem;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

@TestComponent
public class BlockedPersonItem implements PrivateItem {

    private static final String ADDRESS = "/api/v1/blocked-people/";

    private final JdbcClient jdbc;

    BlockedPersonItem(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return ADDRESS + "{blockId}";
    }

    @Override
    public String create(UUID accountId) {
        return ADDRESS
                + jdbc.sql("INSERT INTO access_blocks (account_id, blocked_id) VALUES (?, ?) RETURNING id")
                        .params(accountId, SharedThingItem.insertPerson(jdbc))
                        .query(UUID.class)
                        .single();
    }
}
