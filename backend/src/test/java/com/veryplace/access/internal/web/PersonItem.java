package com.veryplace.access.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.access.internal.service.PeopleService;
import com.veryplace.ownership.SharedPrivateItem;
import com.veryplace.ownership.SharedPrivateItem.Shared;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** One person in the list of a collection. */
@TestComponent
public class PersonItem implements SharedPrivateItem {

    private final PeopleService people;
    private final JdbcClient jdbc;

    PersonItem(PeopleService people, JdbcClient jdbc) {
        this.people = people;
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/access/{kind}/{itemId}/people/{personId}";
    }

    @Override
    public String create(UUID ownerId) {
        String collection = SharedThingItem.create(jdbc, people, ownerId);
        UUID personId = people.findPeople(ownerId, AccessKind.COLLECTION, SharedPrivateItem.lastIdOf(collection))
                .getFirst()
                .id();

        return collection + "/people/" + personId;
    }

    /** Only somebody who was removed can come back. */
    @Override
    public String createFor(String address, UUID ownerId) {
        String created = create(ownerId);

        if (address.endsWith("/restore")) {
            String[] parts = created.split("/");
            people.takeAway(
                    ownerId, AccessKind.COLLECTION, UUID.fromString(parts[5]), SharedPrivateItem.lastIdOf(created));
        }

        return created;
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of("PATCH /api/v1/access/{kind}/{itemId}/people/{personId}", "{\"right\": \"EDIT\"}");
    }

    @Override
    public Optional<String> findSaved(String address) {
        return jdbc.sql("SELECT CAST(p AS TEXT) FROM access_people p WHERE id = ?")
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
        return new Shared(AccessKind.COLLECTION, UUID.fromString(address.split("/")[5]));
    }
}
