package com.veryplace.collections.internal.web;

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

/** Something that a person does in a collection, for the ones who give work there. */
@TestComponent
public class WorkItem implements SharedPrivateItem {

    private final JdbcClient jdbc;

    WorkItem(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/collections/{collectionId}/work/{workId}";
    }

    @Override
    public String create(UUID ownerId) {
        UUID collectionId = TestCollections.insert(jdbc, ownerId);

        return "/api/v1/collections/%s/work/%s".formatted(collectionId, insertWork(jdbc, collectionId, ownerId));
    }

    /** The owner has it. */
    static UUID insertWork(JdbcClient jdbc, UUID collectionId, UUID ownerId) {
        UUID placeId = CollectionItem.insertPlace(jdbc, collectionId, CollectionItem.insertNote(jdbc, ownerId));

        return jdbc.sql(
                        "INSERT INTO collection_work (collection_id, place_id, account_id) VALUES (?, ?, ?) RETURNING id")
                .params(collectionId, placeId, ownerId)
                .query(UUID.class)
                .single();
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of("PUT /api/v1/collections/{collectionId}/work/{workId}", "{\"isDone\": true}");
    }

    @Override
    public Optional<String> findSaved(String address) {
        return Optional.of(findSaved(jdbc, address));
    }

    static String findSaved(JdbcClient jdbc, String address) {
        return jdbc.sql("SELECT CAST(w AS TEXT) FROM collection_work w WHERE id = ?")
                .param(SharedPrivateItem.lastIdOf(address))
                .query(String.class)
                .optional()
                .orElse("nobody has it");
    }

    @Override
    public Map<String, Right> rights() {
        return Map.of(
                "PUT /api/v1/collections/{collectionId}/work/{workId}", Right.EDIT,
                "DELETE /api/v1/collections/{collectionId}/work/{workId}", Right.EDIT);
    }

    @Override
    public Shared sharedFor(String address, UUID ownerId) {
        return new Shared(AccessKind.COLLECTION, UUID.fromString(address.split("/")[4]));
    }
}
