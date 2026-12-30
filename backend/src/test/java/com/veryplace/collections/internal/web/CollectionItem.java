package com.veryplace.collections.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.collections.internal.service.CollectionService;
import com.veryplace.collections.internal.service.CollectionShareService;
import com.veryplace.ownership.SharedPrivateItem;
import com.veryplace.ownership.SharedPrivateItem.Shared;
import com.veryplace.sharing.AccessRules;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

@TestComponent
public class CollectionItem implements SharedPrivateItem {

    private final CollectionService collections;
    private final CollectionShareService shares;
    private final JdbcClient jdbc;

    /** A thing of the last owner that is in no collection yet. */
    private UUID noteId;

    /** Somebody sent it for the last collection. */
    private UUID waitingId;

    CollectionItem(CollectionService collections, CollectionShareService shares, JdbcClient jdbc) {
        this.collections = collections;
        this.shares = shares;
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/collections/{collectionId}";
    }

    @Override
    public String create(UUID ownerId) {
        UUID collectionId = createWithoutALink(ownerId);
        shares.share(ownerId, collectionId, null, new AccessRules(null, null, null));

        return "/api/v1/collections/" + collectionId;
    }

    /** Only a collection without a link can get one. */
    @Override
    public String createFor(String address, UUID ownerId) {
        return address.endsWith("/share") && address.startsWith("POST ")
                ? "/api/v1/collections/" + createWithoutALink(ownerId)
                : create(ownerId);
    }

    /** Each one has another name, because a user can have a name only once. */
    private UUID createWithoutALink(UUID ownerId) {
        noteId = insertNote(jdbc, ownerId);

        UUID collectionId = collections
                .create(ownerId, "Trips " + UUID.randomUUID(), null)
                .collection()
                .getId();
        waitingId = insertWaitingNote(jdbc, collectionId);

        return collectionId;
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of(
                "PATCH /api/v1/collections/{collectionId}",
                "{\"name\": \"Work\"}",
                "POST /api/v1/collections/{collectionId}/things",
                "{\"things\": [{\"kind\": \"NOTE\", \"id\": \"%s\"}]}".formatted(noteId),
                "POST /api/v1/collections/{collectionId}/sections",
                "{\"title\": \"Day 1\"}",
                "PUT /api/v1/collections/{collectionId}/ticks",
                "{\"placeIds\": [\"%s\"], \"isTicked\": true}".formatted(UUID.randomUUID()),
                "POST /api/v1/collections/{collectionId}/share",
                "{}",
                "PATCH /api/v1/collections/{collectionId}/share",
                "{\"maxOpens\": 5}",
                "PUT /api/v1/collections/{collectionId}/collecting",
                "{\"needsLogin\": false, \"showsThings\": false, \"maxThings\": 5}",
                "POST /api/v1/collections/{collectionId}/waiting-things/keep",
                "{\"ids\": [\"%s\"]}".formatted(waitingId),
                "POST /api/v1/collections/{collectionId}/waiting-things/delete",
                "{\"ids\": [\"%s\"]}".formatted(waitingId));
    }

    private static UUID insertWaitingNote(JdbcClient jdbc, UUID collectionId) {
        return jdbc.sql("""
                        INSERT INTO collection_waiting_things (collection_id, kind, text, person_name, key_hash)
                        VALUES (?, 'NOTE', 'Bring water', 'Ravi', '\\x01') RETURNING id
                        """).param(collectionId).query(UUID.class).single();
    }

    static UUID insertNote(JdbcClient jdbc, UUID ownerId) {
        return jdbc.sql(
                        "INSERT INTO notes (account_id, title, content, text) VALUES (?, 'Trip', '{}', '') RETURNING id")
                .param(ownerId)
                .query(UUID.class)
                .single();
    }

    @Override
    public Map<String, Right> rights() {
        return Map.of(
                "GET /api/v1/collections/{collectionId}", Right.VIEW,
                "PUT /api/v1/collections/{collectionId}/ticks", Right.VIEW,
                "POST /api/v1/collections/{collectionId}/sections", Right.EDIT);
    }

    @Override
    public Shared sharedFor(String address, UUID ownerId) {
        return new Shared(AccessKind.COLLECTION, SharedPrivateItem.lastIdOf(address));
    }
}
