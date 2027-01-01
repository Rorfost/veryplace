package com.veryplace.collections.internal.web;

import static java.util.Map.entry;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.collections.internal.service.CollectionService;
import com.veryplace.collections.internal.service.CollectionShareService;
import com.veryplace.common.TestPictures;
import com.veryplace.files.internal.service.CollectionCovers;
import com.veryplace.ownership.SharedPrivateItem;
import com.veryplace.sharing.AccessRules;
import com.veryplace.votes.internal.web.VoteItem;
import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

@TestComponent
public class CollectionItem implements SharedPrivateItem {

    private final CollectionService collections;
    private final CollectionShareService shares;
    private final CollectionCovers covers;
    private final JdbcClient jdbc;

    /** A thing of the last owner that is in no collection yet. */
    private UUID noteId;

    /** The place of the only thing in the last collection. */
    private UUID placeId;

    /** Somebody sent it for the last collection. */
    private UUID waitingId;

    CollectionItem(
            CollectionService collections, CollectionShareService shares, CollectionCovers covers, JdbcClient jdbc) {
        this.collections = collections;
        this.shares = shares;
        this.covers = covers;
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

        boolean isAboutTheLink =
                Stream.of("/share", "/analytics", "/qr-code", "/publication").anyMatch(address::contains);

        if (isAboutTheLink && !address.startsWith("POST ")) {
            shares.share(ownerId, collectionId, null, new AccessRules(null, null, null));
        }

        if (address.equals("PUT /api/v1/collections/{collectionId}/publication")) {
            turnProfileOn(ownerId);
        }

        if (address.equals("GET /api/v1/collections/{collectionId}/cover")) {
            byte[] picture = TestPictures.draw("png", 40, 30, Color.BLUE);
            covers.change(ownerId, collectionId, new ByteArrayInputStream(picture));
        }

        return "/api/v1/collections/" + collectionId;
    }

    /** Only somebody with a public profile can publish a collection. */
    private void turnProfileOn(UUID ownerId) {
        jdbc.sql("INSERT INTO usernames (username, account_id) VALUES (?, ?) ON CONFLICT DO NOTHING")
                .params("u" + ownerId.toString().replace("-", "").substring(16), ownerId)
                .update();
        jdbc.sql("INSERT INTO profiles (account_id, is_on) VALUES (?, TRUE) ON CONFLICT DO NOTHING")
                .param(ownerId)
                .update();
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
                entry("POST /api/v1/collections/{collectionId}/comments", "{\"text\": \"Nice\"}"),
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
        return Map.ofEntries(
                entry("GET /api/v1/collections/{collectionId}", Right.VIEW),
                entry("GET /api/v1/collections/{collectionId}/cover", Right.VIEW),
                entry("PUT /api/v1/collections/{collectionId}/follow", Right.VIEW),
                entry("DELETE /api/v1/collections/{collectionId}/follow", Right.VIEW),
                entry("PUT /api/v1/collections/{collectionId}/ticks", Right.VIEW),
                entry("GET /api/v1/collections/{collectionId}/votes", Right.VIEW),
                entry("GET /api/v1/collections/{collectionId}/comments", Right.VIEW),
                entry("POST /api/v1/collections/{collectionId}/comments", Right.VIEW),
                entry("GET /api/v1/collections/{collectionId}/work", Right.VIEW),
                entry("POST /api/v1/collections/{collectionId}/votes", Right.EDIT),
                entry("POST /api/v1/collections/{collectionId}/given-work", Right.EDIT),
                entry("POST /api/v1/collections/{collectionId}/sections", Right.EDIT));
    }

    @Override
    public Shared sharedFor(String address, UUID ownerId) {
        return new Shared(AccessKind.COLLECTION, SharedPrivateItem.lastIdOf(address));
    }
}
