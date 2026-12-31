package com.veryplace.access.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.access.internal.persistence.AccessPeopleRepository;
import com.veryplace.access.internal.service.PeopleService;
import com.veryplace.collections.TestCollections;
import com.veryplace.ownership.PrivateItem;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** A place in the list "Shared with me". It belongs to the person who got the thing. */
@TestComponent
public class SharedWithMeItem implements PrivateItem {

    private static final String ADDRESS = "/api/v1/shared-with-me/";

    private final PeopleService people;
    private final AccessPeopleRepository repository;
    private final JdbcClient jdbc;

    SharedWithMeItem(PeopleService people, AccessPeopleRepository repository, JdbcClient jdbc) {
        this.people = people;
        this.repository = repository;
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return ADDRESS + "{sharedId}";
    }

    @Override
    public String create(UUID accountId) {
        UUID ownerId = SharedThingItem.insertPerson(jdbc);
        UUID collectionId = TestCollections.insert(jdbc, ownerId);
        people.give(ownerId, AccessKind.COLLECTION, collectionId, accountId, Right.VIEW);

        return ADDRESS
                + repository
                        .findPerson(accountId, ownerId, AccessKind.COLLECTION, collectionId)
                        .orElseThrow()
                        .id();
    }

    @Override
    public Optional<String> findSaved(String address) {
        return jdbc.sql("""
                        SELECT CAST(p AS TEXT) || (SELECT count(*) FROM access_blocks b WHERE b.blocked_id = p.owner_id)
                        FROM access_people p WHERE id = ?
                        """)
                .param(UUID.fromString(address.substring(ADDRESS.length())))
                .query(String.class)
                .optional();
    }
}
