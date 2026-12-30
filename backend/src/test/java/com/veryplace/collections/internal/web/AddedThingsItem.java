package com.veryplace.collections.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import com.veryplace.ownership.SharedPrivateItem;
import com.veryplace.ownership.SharedPrivateItem.Shared;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** What one person added to a collection. Only the owner can delete all of it. */
@TestComponent
public class AddedThingsItem implements SharedPrivateItem {

    private final JdbcClient jdbc;

    AddedThingsItem(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/collections/{collectionId}/people/{personId}";
    }

    @Override
    public String create(UUID ownerId) {
        UUID personId = UUID.randomUUID();
        UUID noteId = CollectionItem.insertNote(jdbc, ownerId);
        UUID collectionId = TestCollections.insertWith(jdbc, ownerId, ThingKind.NOTE, noteId);

        jdbc.sql("UPDATE collection_things SET added_by = ? WHERE thing_id = ?")
                .params(personId, noteId)
                .update();
        UUID placeInTheList = jdbc.sql("""
                        INSERT INTO access_people (kind, item_id, owner_id, account_id, access_right)
                        VALUES ('COLLECTION', ?, ?, ?, 'EDIT') RETURNING id
                        """)
                .params(collectionId, ownerId, personId)
                .query(UUID.class)
                .single();

        return "/api/v1/collections/%s/people/%s".formatted(collectionId, placeInTheList);
    }

    @Override
    public Optional<String> findSaved(String address) {
        return jdbc.sql("""
                        SELECT CAST(count(*) AS TEXT) FROM collection_things p JOIN notes n ON n.id = p.thing_id
                        WHERE p.collection_id = ? AND n.deleted_at IS NULL
                        """).param(collectionIdOf(address)).query(String.class).optional();
    }

    @Override
    public Map<String, Right> rights() {
        return Map.of();
    }

    @Override
    public Shared sharedFor(String address, UUID ownerId) {
        return new Shared(AccessKind.COLLECTION, collectionIdOf(address));
    }

    private static UUID collectionIdOf(String address) {
        return UUID.fromString(address.split("/")[4]);
    }
}
