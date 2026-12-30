package com.veryplace.collections.internal;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.collections.TestCollections;
import com.veryplace.ownership.SharedPrivateItem;
import com.veryplace.ownership.SharedPrivateItem.Shared;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** A collection in the list "Shared by me". Also somebody who can edit it can never close it. */
@TestComponent
public class OpenDoorItem implements SharedPrivateItem {

    private final JdbcClient jdbc;

    OpenDoorItem(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/shared-by-me/{kind}/{itemId}";
    }

    @Override
    public String create(UUID ownerId) {
        return "/api/v1/shared-by-me/COLLECTION/" + TestCollections.insert(jdbc, ownerId);
    }

    @Override
    public Optional<String> findSaved(String address) {
        return jdbc.sql("SELECT CAST(count(*) AS TEXT) FROM access_closed WHERE item_id = ?")
                .param(SharedPrivateItem.lastIdOf(address))
                .query(String.class)
                .optional();
    }

    @Override
    public Map<String, Right> rights() {
        return Map.of();
    }

    @Override
    public Shared sharedFor(String address, UUID ownerId) {
        return new Shared(AccessKind.COLLECTION, SharedPrivateItem.lastIdOf(address));
    }
}
