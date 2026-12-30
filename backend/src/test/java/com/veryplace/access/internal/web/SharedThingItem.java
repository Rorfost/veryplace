package com.veryplace.access.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.access.internal.service.PeopleService;
import com.veryplace.collections.TestCollections;
import com.veryplace.ownership.SharedPrivateItem;
import com.veryplace.ownership.SharedPrivateItem.Shared;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** The list of people of a collection. Somebody who can edit the collection sees only the names. */
@TestComponent
public class SharedThingItem implements SharedPrivateItem {

    private final PeopleService people;
    private final JdbcClient jdbc;

    SharedThingItem(PeopleService people, JdbcClient jdbc) {
        this.people = people;
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/access/{kind}/{itemId}";
    }

    @Override
    public String create(UUID ownerId) {
        return create(jdbc, people, ownerId);
    }

    /** With one person in the list, who has a username. */
    static String create(JdbcClient jdbc, PeopleService people, UUID ownerId) {
        UUID personId = insertPerson(jdbc);
        UUID collectionId = TestCollections.insert(jdbc, ownerId);
        people.give(ownerId, AccessKind.COLLECTION, collectionId, personId, Right.VIEW);

        return "/api/v1/access/COLLECTION/" + collectionId;
    }

    static UUID insertPerson(JdbcClient jdbc) {
        UUID id = jdbc.sql("INSERT INTO accounts (email, name) VALUES (?, 'Ravi') RETURNING id")
                .param(UUID.randomUUID() + "@example.com")
                .query(UUID.class)
                .single();
        jdbc.sql("INSERT INTO usernames (username, account_id) VALUES ('role_test', ?) ON CONFLICT DO NOTHING")
                .param(id)
                .update();

        return id;
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of(
                "PATCH /api/v1/access/{kind}/{itemId}",
                "{\"canBeCopied\": false}",
                "POST /api/v1/access/{kind}/{itemId}/people",
                """
                {"username": "role_test", "right": "EDIT"}
                """);
    }

    @Override
    public Map<String, Right> rights() {
        return Map.of("GET /api/v1/access/{kind}/{itemId}/others", Right.EDIT);
    }

    @Override
    public Shared sharedFor(String address, UUID ownerId) {
        return new Shared(AccessKind.COLLECTION, SharedPrivateItem.lastIdOf(address));
    }
}
