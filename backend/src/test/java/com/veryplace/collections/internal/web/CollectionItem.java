package com.veryplace.collections.internal.web;

import static java.util.Map.entry;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.collections.internal.service.CollectionService;
import com.veryplace.collections.internal.service.CollectionShareService;
import com.veryplace.ownership.SharedPrivateItem;
import com.veryplace.ownership.SharedPrivateItem.Shared;
import com.veryplace.sharing.AccessRules;
import com.veryplace.votes.internal.web.VoteItem;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

@TestComponent
public class CollectionItem implements SharedPrivateItem {

    private final CollectionService collections;
    private final CollectionShareService shares;
    private final JdbcClient jdbc;

    /** A thing of the last owner that is in no collection yet. */
    private UUID noteId;

    /** The place of the only thing in the last collection. */
    private UUID placeId;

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
        return "/api/v1/collections/" + createWithoutALink(ownerId);
    }

    /** Only a collection without a link can get one. All other addresses about sharing need one. */
    @Override
    public String createFor(String address, UUID ownerId) {
        UUID collectionId = createWithoutALink(ownerId);

        boolean isAboutTheLink = Stream.of("/share", "/analytics", "/qr-code").anyMatch(address::contains);

        if (isAboutTheLink && !address.startsWith("POST ")) {
            shares.share(ownerId, collectionId, null, new AccessRules(null, null, null));
        }

        return "/api/v1/collections/" + collectionId;
    }

    /** Each one has another name, because a user can have a name only once. */
    private UUID createWithoutALink(UUID ownerId) {
        noteId = insertNote(jdbc, ownerId);

        UUID collectionId = collections
                .create(ownerId, "Trips " + UUID.randomUUID(), null)
                .collection()
                .getId();
        waitingId = insertWaitingNote(jdbc, collectionId);
        placeId = insertPlace(jdbc, collectionId, insertNote(jdbc, ownerId));

        return collectionId;
    }

    @Override
    public Map<String, String> bodies() {
        return Map.ofEntries(
                entry("PATCH /api/v1/collections/{collectionId}", "{\"name\": \"Work\"}"),
                entry(
                        "POST /api/v1/collections/{collectionId}/things",
                        "{\"things\": [{\"kind\": \"NOTE\", \"id\": \"%s\"}]}".formatted(noteId)),
                entry("POST /api/v1/collections/{collectionId}/sections", "{\"title\": \"Day 1\"}"),
                entry(
                        "PUT /api/v1/collections/{collectionId}/ticks",
                        "{\"placeIds\": [\"%s\"], \"isTicked\": true}".formatted(UUID.randomUUID())),
                entry("POST /api/v1/collections/{collectionId}/share", "{}"),
                entry("PATCH /api/v1/collections/{collectionId}/share", "{\"maxOpens\": 5}"),
                entry(
                        "PUT /api/v1/collections/{collectionId}/collecting",
                        "{\"needsLogin\": false, \"showsThings\": false, \"maxThings\": 5}"),
                entry(
                        "POST /api/v1/collections/{collectionId}/waiting-things/keep",
                        "{\"ids\": [\"%s\"]}".formatted(waitingId)),
                entry(
                        "POST /api/v1/collections/{collectionId}/waiting-things/delete",
                        "{\"ids\": [\"%s\"]}".formatted(waitingId)),
                entry("POST /api/v1/collections/{collectionId}/votes", VoteItem.NEW_VOTE),
                entry(
                        "PUT /api/v1/collections/{collectionId}/work-rules",
                        "{\"taking\": \"OPEN\", \"checksWork\": false, \"tellsDone\": false}"),
                entry(
                        "POST /api/v1/collections/{collectionId}/given-work",
                        "{\"placeIds\": [\"%s\"]}".formatted(placeId)));
    }

    private static UUID insertWaitingNote(JdbcClient jdbc, UUID collectionId) {
        return jdbc.sql("""
                        INSERT INTO collection_waiting_things (collection_id, kind, text, person_name, key_hash)
                        VALUES (?, 'NOTE', 'Bring water', 'Ravi', '\\x01') RETURNING id
                        """).param(collectionId).query(UUID.class).single();
    }

    static UUID insertPlace(JdbcClient jdbc, UUID collectionId, UUID noteId) {
        return jdbc.sql("""
                        INSERT INTO collection_things (collection_id, kind, thing_id, position)
                        VALUES (?, 'NOTE', ?, 1) RETURNING id
                        """).params(collectionId, noteId).query(UUID.class).single();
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
                "GET /api/v1/collections/{collectionId}/votes", Right.VIEW,
                "GET /api/v1/collections/{collectionId}/work", Right.VIEW,
                "POST /api/v1/collections/{collectionId}/votes", Right.EDIT,
                "POST /api/v1/collections/{collectionId}/given-work", Right.EDIT,
                "POST /api/v1/collections/{collectionId}/sections", Right.EDIT);
    }

    @Override
    public Shared sharedFor(String address, UUID ownerId) {
        return new Shared(AccessKind.COLLECTION, SharedPrivateItem.lastIdOf(address));
    }
}
