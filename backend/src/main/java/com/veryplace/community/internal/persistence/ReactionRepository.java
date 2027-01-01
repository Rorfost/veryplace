package com.veryplace.community.internal.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

/** Who said thank you for a collection, and who saved a copy of it. Each person counts one time. */
@Repository
@RequiredArgsConstructor
public class ReactionRepository {

    private final JdbcClient jdbc;

    public void addThanks(UUID collectionId, UUID accountId) {
        jdbc.sql("INSERT INTO collection_thanks (collection_id, account_id) VALUES (?, ?) ON CONFLICT DO NOTHING")
                .params(collectionId, accountId)
                .update();
    }

    public void removeThanks(UUID collectionId, UUID accountId) {
        jdbc.sql("DELETE FROM collection_thanks WHERE collection_id = ? AND account_id = ?")
                .params(collectionId, accountId)
                .update();
    }

    public void addSave(UUID collectionId, UUID accountId) {
        jdbc.sql("INSERT INTO collection_saves (collection_id, account_id) VALUES (?, ?) ON CONFLICT DO NOTHING")
                .params(collectionId, accountId)
                .update();
    }

    /** Every collection is in the answer. */
    public Map<UUID, ReactionNumbers> count(Collection<UUID> collectionIds) {
        List<ReactionNumbers> numbers = jdbc.sql("""
                        SELECT id AS collection_id,
                            (SELECT count(*) FROM collection_thanks t WHERE t.collection_id = id) AS thanks,
                            (SELECT count(*) FROM collection_saves s WHERE s.collection_id = id) AS saves
                        FROM unnest(?) AS id
                        """)
                .param(arrayOf(collectionIds))
                .query(ReactionNumbers.class)
                .list();

        return numbers.stream().collect(Collectors.toMap(ReactionNumbers::collectionId, Function.identity()));
    }

    public Set<UUID> findThankedAmong(UUID accountId, Collection<UUID> collectionIds) {
        return Set.copyOf(
                jdbc.sql("SELECT collection_id FROM collection_thanks WHERE account_id = ? AND collection_id = ANY(?)")
                        .params(accountId, arrayOf(collectionIds))
                        .query(UUID.class)
                        .list());
    }

    /** The collections that most people like. The first one is the best. */
    public List<UUID> findBest(int max) {
        return jdbc.sql("""
                        SELECT r.collection_id
                        FROM (
                            SELECT collection_id, thanked_at AS happened_at FROM collection_thanks
                            UNION ALL
                            SELECT collection_id, saved_at FROM collection_saves
                        ) AS r
                        JOIN collections c ON c.id = r.collection_id
                        WHERE c.published_at IS NOT NULL AND c.deleted_at IS NULL
                        GROUP BY r.collection_id
                        ORDER BY count(*) DESC, max(r.happened_at) DESC
                        LIMIT ?
                        """).param(max).query(UUID.class).list();
    }

    public List<UUID> findThankedBy(UUID accountId) {
        return findCollections("collection_thanks", "thanked_at", accountId);
    }

    public List<UUID> findSavedBy(UUID accountId) {
        return findCollections("collection_saves", "saved_at", accountId);
    }

    private List<UUID> findCollections(String table, String time, UUID accountId) {
        return jdbc.sql("SELECT collection_id FROM %s WHERE account_id = ? ORDER BY %s".formatted(table, time))
                .param(accountId)
                .query(UUID.class)
                .list();
    }

    private static SqlArrayValue arrayOf(Collection<UUID> ids) {
        return new SqlArrayValue("uuid", ids.toArray());
    }
}
