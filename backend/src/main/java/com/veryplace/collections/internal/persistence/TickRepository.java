package com.veryplace.collections.internal.persistence;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

/** Which steps of a collection one person has ticked off. Never show them to somebody else. */
@Repository
@RequiredArgsConstructor
public class TickRepository {

    private final JdbcClient jdbc;

    /** @return the IDs of the places */
    public Set<UUID> findIn(UUID collectionId, UUID accountId) {
        return jdbc.sql("""
                        SELECT t.place_id FROM collection_ticks t JOIN collection_things p ON p.id = t.place_id
                        WHERE p.collection_id = ? AND t.account_id = ?
                        """).params(collectionId, accountId).query(UUID.class).set();
    }

    /** Leaves out places of other collections. */
    public void add(UUID collectionId, UUID accountId, Collection<UUID> placeIds) {
        jdbc.sql("""
                        INSERT INTO collection_ticks (account_id, place_id)
                        SELECT ?, id FROM collection_things WHERE collection_id = ? AND id = ANY(?)
                        ON CONFLICT DO NOTHING
                        """).params(accountId, collectionId, inDatabase(placeIds)).update();
    }

    public void remove(UUID collectionId, UUID accountId, Collection<UUID> placeIds) {
        jdbc.sql("""
                        DELETE FROM collection_ticks t USING collection_things p
                        WHERE p.id = t.place_id AND p.collection_id = ? AND t.account_id = ? AND p.id = ANY(?)
                        """).params(collectionId, accountId, inDatabase(placeIds)).update();
    }

    private static SqlArrayValue inDatabase(Collection<UUID> ids) {
        return new SqlArrayValue("uuid", ids.toArray());
    }
}
