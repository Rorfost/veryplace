package com.veryplace.collections.internal.persistence;

import com.veryplace.collections.CollectionName;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.ThingsInCollections;
import com.veryplace.search.SearchedCollections;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class DefaultThingsInCollections implements ThingsInCollections, SearchedCollections {

    private final JdbcClient jdbc;

    @Override
    public Set<UUID> findThings(UUID ownerId, UUID collectionId, ThingKind kind) {
        return jdbc.sql("""
                        SELECT p.thing_id FROM collection_things p JOIN collections c ON c.id = p.collection_id
                        WHERE c.id = ? AND c.account_id = ? AND c.deleted_at IS NULL AND p.kind = ?
                        """)
                .params(collectionId, ownerId, kind.name())
                .query(UUID.class)
                .set();
    }

    @Override
    public Set<UUID> findThings(UUID ownerId, UUID collectionId) {
        return jdbc.sql("""
                        SELECT p.thing_id FROM collection_things p JOIN collections c ON c.id = p.collection_id
                        WHERE c.id = ? AND c.account_id = ? AND c.deleted_at IS NULL
                        """).params(collectionId, ownerId).query(UUID.class).set();
    }

    @Override
    public Map<UUID, List<CollectionName>> findCollections(UUID ownerId, ThingKind kind, Collection<UUID> thingIds) {
        return find(ownerId, kind, new SqlArrayValue("uuid", thingIds.toArray()));
    }

    @Override
    public Map<UUID, List<CollectionName>> findCollections(UUID ownerId, ThingKind kind) {
        return find(ownerId, kind, null);
    }

    /** @param thingIds {@code null} for all */
    private Map<UUID, List<CollectionName>> find(UUID ownerId, ThingKind kind, SqlArrayValue thingIds) {
        Map<UUID, List<CollectionName>> found = new HashMap<>();

        jdbc.sql("""
                        SELECT p.thing_id, c.id, c.name
                        FROM collection_things p JOIN collections c ON c.id = p.collection_id
                        WHERE c.account_id = :ownerId AND c.deleted_at IS NULL AND p.kind = :kind
                            AND (CAST(:thingIds AS UUID[]) IS NULL OR p.thing_id = ANY(:thingIds))
                        ORDER BY lower(c.name)
                        """)
                .param("ownerId", ownerId)
                .param("kind", kind.name())
                .param("thingIds", thingIds)
                .query(row -> {
                    found.computeIfAbsent(row.getObject("thing_id", UUID.class), id -> new ArrayList<>())
                            .add(new CollectionName(row.getObject("id", UUID.class), row.getString("name")));
                });

        return found;
    }
}
