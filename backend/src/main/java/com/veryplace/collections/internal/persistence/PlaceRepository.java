package com.veryplace.collections.internal.persistence;

import com.veryplace.collections.ThingKind;
import java.sql.Types;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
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

    private static final String COLUMNS =
            "p.id, p.collection_id, p.kind, p.thing_id, p.section_id, p.is_private, p.added_by, p.added_by_name, p.news_at, p.news_by";

    private final JdbcClient jdbc;

    /** In the order of the user, with all sections. */
    public List<Place> findIn(UUID collectionId) {
        return jdbc.sql("""
                        SELECT %s FROM collection_things p LEFT JOIN collection_sections s ON s.id = p.section_id
                        WHERE p.collection_id = ?
                        ORDER BY s.position NULLS FIRST, s.id, p.position, p.id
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

    /** What everybody sees who can open these collections of one owner. In no order. */
    public List<Place> findPublicIn(UUID ownerId, Collection<UUID> collectionIds) {
        return jdbc.sql("""
                        SELECT %s FROM collection_things p JOIN collections c ON c.id = p.collection_id
                        WHERE c.account_id = ? AND c.id = ANY(?) AND c.deleted_at IS NULL AND NOT p.is_private
                        """.formatted(COLUMNS))
                .params(ownerId, new SqlArrayValue("uuid", collectionIds.toArray()))
                .query(Place.class)
                .list();
    }

    /**
     * At the end of the collection.
     *
     * @param addedBy {@code null} for the owner
     * @param addedByName {@code null} for everybody with an account
     */
    public void add(UUID collectionId, ThingKind kind, UUID thingId, UUID addedBy, String addedByName) {
        jdbc.sql("""
                        INSERT INTO collection_things (collection_id, kind, thing_id, added_by, added_by_name, news_by, position)
                        SELECT :collectionId, :kind, :thingId, :addedBy, :addedByName, :addedBy, COALESCE(max(position), 0) + 1
                        FROM collection_things WHERE collection_id = :collectionId
                        """)
                .param("collectionId", collectionId)
                .param("kind", kind.name())
                .param("thingId", thingId)
                .param("addedBy", addedBy, Types.OTHER)
                .param("addedByName", addedByName, Types.VARCHAR)
                .update();
    }

    /** For a collection that has nothing yet, in this order. The same thing two times gets only the first place. */
    public void addAll(UUID collectionId, List<NewPlace> newPlaces) {
        jdbc.sql("""
                        INSERT INTO collection_things (collection_id, kind, thing_id, section_id, position)
                        SELECT :collectionId, kind, thing_id, section_id, position
                        FROM unnest(:kinds, :thingIds, :sectionIds)
                            WITH ORDINALITY AS added (kind, thing_id, section_id, position)
                        ORDER BY position
                        ON CONFLICT DO NOTHING
                        """)
                .param("collectionId", collectionId)
                .param("kinds", arrayOf("text", newPlaces, place -> place.kind().name()))
                .param("thingIds", arrayOf("uuid", newPlaces, NewPlace::thingId))
                .param("sectionIds", arrayOf("uuid", newPlaces, NewPlace::sectionId))
                .update();
    }

    private static SqlArrayValue arrayOf(String type, List<NewPlace> places, Function<NewPlace, Object> field) {
        return new SqlArrayValue(type, places.stream().map(field).toArray());
    }

    /** @param sectionId {@code null} for a thing above the first heading */
    public record NewPlace(ThingKind kind, UUID thingId, UUID sectionId) {}

    /** Whose collection this is. Empty when the thing is not there, when it is private, and for a collection in the trash. */
    public Optional<UUID> findOwnerOfPublic(UUID collectionId, ThingKind kind, UUID thingId) {
        return jdbc.sql("""
                        SELECT c.account_id FROM collection_things p JOIN collections c ON c.id = p.collection_id
                        WHERE c.id = ? AND c.deleted_at IS NULL AND NOT p.is_private AND p.kind = ? AND p.thing_id = ?
                        """)
                .params(collectionId, kind.name(), thingId)
                .query(UUID.class)
                .optional();
    }

    /** Others see the thing for the first time when it is not private any more, so then it is new. */
    public void changePrivacy(UUID placeId, boolean isPrivate) {
        jdbc.sql("""
                        UPDATE collection_things
                        SET is_private = :isPrivate, news_at = CASE WHEN :isPrivate THEN news_at ELSE now() END
                        WHERE id = :placeId AND is_private <> :isPrivate
                        """).param("isPrivate", isPrivate).param("placeId", placeId).update();
    }

    /**
     * In all collections of the owner. The followers of these collections hear about it.
     *
     * @param personId who changed the thing. {@code null} for the owner
     */
    public void markAsNews(UUID ownerId, ThingKind kind, UUID thingId, UUID personId) {
        jdbc.sql("""
                        UPDATE collection_things p SET news_at = now(), news_by = :personId
                        FROM collections c
                        WHERE c.id = p.collection_id
                            AND c.account_id = :ownerId
                            AND p.kind = :kind
                            AND p.thing_id = :thingId
                        """)
                .param("personId", personId, Types.OTHER)
                .param("ownerId", ownerId)
                .param("kind", kind.name())
                .param("thingId", thingId)
                .update();
    }

    /** @param sectionId {@code null} for the start of the collection. The order inside of a section is the one of {@link #sort} */
    public void moveToSection(Collection<UUID> placeIds, UUID sectionId) {
        jdbc.sql("UPDATE collection_things SET section_id = :sectionId WHERE id = ANY(:placeIds)")
                .param("sectionId", sectionId, Types.OTHER)
                .param("placeIds", new SqlArrayValue("uuid", placeIds.toArray()))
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
