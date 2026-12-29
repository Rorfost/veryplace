package com.veryplace.collections.internal.persistence;

import com.veryplace.collections.ThingKind;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

/**
 * The places in collections, together with the ones of things in the trash.
 *
 * <p>Lock the collection with {@link CollectionRepository#findAndLockByIdAndAccountId} before every change.
 */
@Repository
@RequiredArgsConstructor
public class PlaceRepository {

    private static final String COLUMNS = "p.id, p.collection_id, p.kind, p.thing_id";

    private final JdbcClient jdbc;

    /** In the order of the user. */
    public List<Place> findIn(UUID collectionId) {
        return jdbc.sql("""
                        SELECT %s FROM collection_things p WHERE p.collection_id = ? ORDER BY p.position, p.id
                        """.formatted(COLUMNS))
                .param(collectionId)
                .query(Place.class)
                .list();
    }

    /** The places in all collections of a user, without the collections in the trash. In no order. */
    public List<Place> findAllOf(UUID accountId) {
        return jdbc.sql("""
                        SELECT %s FROM collection_things p JOIN collections c ON c.id = p.collection_id
                        WHERE c.account_id = ? AND c.deleted_at IS NULL
                        """.formatted(COLUMNS))
                .param(accountId)
                .query(Place.class)
                .list();
    }

    /** In which collections of this user a thing is, without the collections in the trash. */
    public List<Place> findPlacesOf(UUID accountId, ThingKind kind, UUID thingId) {
        return jdbc.sql("""
                        SELECT %s FROM collection_things p JOIN collections c ON c.id = p.collection_id
                        WHERE c.account_id = ? AND c.deleted_at IS NULL AND p.kind = ? AND p.thing_id = ?
                        """.formatted(COLUMNS))
                .params(accountId, kind.name(), thingId)
                .query(Place.class)
                .list();
    }

    /** At the end of the collection. */
    public void add(UUID collectionId, ThingKind kind, UUID thingId) {
        jdbc.sql("""
                        INSERT INTO collection_things (collection_id, kind, thing_id, position)
                        SELECT :collectionId, :kind, :thingId, COALESCE(max(position), 0) + 1
                        FROM collection_things WHERE collection_id = :collectionId
                        """)
                .param("collectionId", collectionId)
                .param("kind", kind.name())
                .param("thingId", thingId)
                .update();
    }

    /** @param placeIds all places of one collection, in their new order */
    public void sort(List<UUID> placeIds) {
        jdbc.sql("""
                        UPDATE collection_things p SET position = sorted.position
                        FROM unnest(?) WITH ORDINALITY AS sorted (id, position)
                        WHERE p.id = sorted.id AND p.position <> sorted.position
                        """).param(new SqlArrayValue("uuid", placeIds.toArray())).update();
    }

    /** @return false when the collection has no such place */
    public boolean delete(UUID collectionId, UUID placeId) {
        return jdbc.sql("DELETE FROM collection_things WHERE collection_id = ? AND id = ?")
                        .params(collectionId, placeId)
                        .update()
                == 1;
    }

    /** For things that are gone for good, also in collections in the trash. */
    public void deletePlacesOf(UUID accountId, Collection<UUID> thingIds) {
        jdbc.sql("""
                        DELETE FROM collection_things p USING collections c
                        WHERE c.id = p.collection_id AND c.account_id = ? AND p.thing_id = ANY(?)
                        """)
                .params(accountId, new SqlArrayValue("uuid", thingIds.toArray()))
                .update();
    }
}
