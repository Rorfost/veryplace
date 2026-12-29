package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.service.CollectionDetails;
import com.veryplace.collections.internal.service.CollectionService;
import com.veryplace.ownership.PrivateItem;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

@TestComponent
public class CollectionItem implements PrivateItem {

    private final CollectionService collections;
    private final JdbcClient jdbc;

    /** A thing of the last owner that is in no collection yet. */
    private UUID noteId;

    CollectionItem(CollectionService collections, JdbcClient jdbc) {
        this.collections = collections;
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/collections/{collectionId}";
    }

    /** Each one has another name, because a user can have a name only once. */
    @Override
    public String create(UUID ownerId) {
        noteId = insertNote(jdbc, ownerId);

        CollectionDetails created = collections.create(ownerId, "Trips " + UUID.randomUUID(), null);

        return "/api/v1/collections/" + created.collection().getId();
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of(
                "PATCH /api/v1/collections/{collectionId}",
                "{\"name\": \"Work\"}",
                "POST /api/v1/collections/{collectionId}/things",
                "{\"things\": [{\"kind\": \"NOTE\", \"id\": \"%s\"}]}".formatted(noteId));
    }

    static UUID insertNote(JdbcClient jdbc, UUID ownerId) {
        return jdbc.sql(
                        "INSERT INTO notes (account_id, title, content, text) VALUES (?, 'Trip', '{}', '') RETURNING id")
                .param(ownerId)
                .query(UUID.class)
                .single();
    }
}
