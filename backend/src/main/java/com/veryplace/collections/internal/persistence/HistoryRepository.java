package com.veryplace.collections.internal.persistence;

import com.veryplace.collections.ThingKind;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** What happened in collections. In all methods, {@code null} for a person means the owner of the collection. */
@Repository
@RequiredArgsConstructor
public class HistoryRepository {

    private static final String COLUMNS = "id, person_id, action, kind, thing_id, place_id, happened_at";

    private final JdbcClient jdbc;

    public void addAdded(UUID collectionId, UUID personId, ThingKind kind, UUID thingId) {
        jdbc.sql("""
                        INSERT INTO collection_history (collection_id, person_id, action, kind, thing_id)
                        VALUES (:collectionId, :personId, 'ADDED', :kind, :thingId)
                        """)
                .param("collectionId", collectionId)
                .param("personId", personId, Types.OTHER)
                .param("kind", kind.name())
                .param("thingId", thingId)
                .update();
    }

    /** Call it before the place is gone. */
    public void addTakenOut(UUID placeId, UUID personId) {
        jdbc.sql("""
                        INSERT INTO collection_history
                            (collection_id, person_id, action, kind, thing_id,
                                place_id, section_id, position, is_private, added_by, added_by_name)
                        SELECT collection_id, :personId, 'TAKEN_OUT', kind, thing_id,
                            id, section_id, position, is_private, added_by, added_by_name
                        FROM collection_things WHERE id = :placeId
                        """)
                .param("placeId", placeId)
                .param("personId", personId, Types.OTHER)
                .update();
    }

    /**
     * In all collections of the owner that show the thing to others.
     *
     * @param quietFor who added or changed the same thing in this time gets no second entry
     */
    public void addChanged(UUID ownerId, UUID personId, ThingKind kind, UUID thingId, Duration quietFor) {
        jdbc.sql("""
                        INSERT INTO collection_history (collection_id, person_id, action, kind, thing_id)
                        SELECT c.id, :personId, 'CHANGED', p.kind, p.thing_id
                        FROM collection_things p JOIN collections c ON c.id = p.collection_id
                        WHERE c.account_id = :ownerId
                            AND c.deleted_at IS NULL
                            AND NOT p.is_private
                            AND p.kind = :kind
                            AND p.thing_id = :thingId
                            AND NOT EXISTS (
                                SELECT 1 FROM collection_history h
                                WHERE h.collection_id = c.id
                                    AND h.person_id = :personId
                                    AND h.kind = p.kind
                                    AND h.thing_id = p.thing_id
                                    AND h.action <> 'TAKEN_OUT'
                                    AND h.happened_at > :quietSince)
                        """)
                .param("ownerId", ownerId)
                .param("personId", personId)
                .param("kind", kind.name())
                .param("thingId", thingId)
                .param("quietSince", Timestamp.from(Instant.now().minus(quietFor)))
                .update();
    }

    /**
     * The newest is first.
     *
     * @param before the last entry of the page before, or {@code null} for the first page
     */
    public List<HistoryEntry> find(UUID collectionId, UUID before, int max) {
        return jdbc.sql("""
                        SELECT %s FROM collection_history
                        WHERE collection_id = :collectionId AND (:before::uuid IS NULL OR id < :before::uuid)
                        ORDER BY id DESC LIMIT :max
                        """.formatted(COLUMNS))
                .param("collectionId", collectionId)
                .param("before", before)
                .param("max", max)
                .query(HistoryEntry.class)
                .list();
    }

    /** The last time that somebody took the thing out of this place. */
    public Optional<HistoryEntry> findTakenOut(UUID collectionId, UUID placeId) {
        return jdbc.sql("""
                        SELECT %s FROM collection_history
                        WHERE collection_id = ? AND place_id = ? ORDER BY id DESC LIMIT 1
                        """.formatted(COLUMNS))
                .params(collectionId, placeId)
                .query(HistoryEntry.class)
                .optional();
    }

    /** The thing gets the same place as before. Does nothing when it is in the collection already. */
    public void putBack(UUID entryId) {
        jdbc.sql("""
                        INSERT INTO collection_things
                            (id, collection_id, kind, thing_id, section_id, position, is_private, added_by, added_by_name)
                        SELECT place_id, collection_id, kind, thing_id, section_id, position, is_private, added_by, added_by_name
                        FROM collection_history WHERE id = ?
                        ON CONFLICT DO NOTHING
                        """).param(entryId).update();
    }

    public void delete(UUID entryId) {
        jdbc.sql("DELETE FROM collection_history WHERE id = ?").param(entryId).update();
    }

    public void deleteFromBefore(Instant time) {
        jdbc.sql("DELETE FROM collection_history WHERE happened_at < ?")
                .param(Timestamp.from(time))
                .update();
    }
}
