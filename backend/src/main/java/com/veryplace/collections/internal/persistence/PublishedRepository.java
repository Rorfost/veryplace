package com.veryplace.collections.internal.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

/** Which collections everybody can find. A collection in the trash is never one of them. */
@Repository
@RequiredArgsConstructor
public class PublishedRepository {

    private static final String SELECT = """
            SELECT c.id, c.account_id, c.name, c.description, c.cover_pattern, c.cover_picture_id, c.published_at,
                (SELECT count(*) FROM collection_things p WHERE p.collection_id = c.id AND NOT p.is_private) AS things
            FROM collections c
            WHERE c.published_at IS NOT NULL AND c.deleted_at IS NULL
            """;

    private final JdbcClient jdbc;

    public boolean isPublished(UUID collectionId) {
        return jdbc.sql("SELECT published_at IS NOT NULL FROM collections WHERE id = ?")
                .param(collectionId)
                .query(Boolean.class)
                .single();
    }

    public int countOf(UUID accountId) {
        return jdbc.sql("""
                        SELECT count(*) FROM collections
                        WHERE account_id = ? AND published_at IS NOT NULL AND deleted_at IS NULL
                        """).param(accountId).query(Integer.class).single();
    }

    public void publish(UUID collectionId) {
        jdbc.sql("UPDATE collections SET published_at = now() WHERE id = ? AND published_at IS NULL")
                .param(collectionId)
                .update();
    }

    public void withdraw(UUID collectionId) {
        jdbc.sql("UPDATE collections SET published_at = NULL WHERE id = ?")
                .param(collectionId)
                .update();
    }

    /**
     * @param query for {@code to_tsquery}. {@code null} finds all
     * @param namedOwner every collection of this user fits the query too. Can be {@code null}
     * @param owners {@code null} for everybody
     * @param after the last collection of the page before, or {@code null}
     */
    public List<PublishedCollection> findNewest(String query, UUID namedOwner, Set<UUID> owners, UUID after, int max) {
        return jdbc.sql(SELECT + """
                            AND (CAST(:query AS TEXT) IS NULL
                                OR to_search_words(c.name, c.description) @@ to_tsquery('simple', :query)
                                OR c.account_id = CAST(:namedOwner AS UUID))
                            AND (CAST(:owners AS UUID[]) IS NULL OR c.account_id = ANY(:owners))
                            AND (CAST(:after AS UUID) IS NULL OR (c.published_at, c.id) < (
                                SELECT a.published_at, a.id FROM collections a WHERE a.id = :after))
                        ORDER BY c.published_at DESC, c.id DESC
                        LIMIT :max
                        """)
                .param("query", query)
                .param("namedOwner", namedOwner)
                .param("owners", owners == null ? null : arrayOf(owners))
                .param("after", after)
                .param("max", max)
                .query(PublishedCollection.class)
                .list();
    }

    public List<PublishedCollection> findAmong(Collection<UUID> collectionIds) {
        return jdbc.sql(SELECT + " AND c.id = ANY(?)")
                .param(arrayOf(collectionIds))
                .query(PublishedCollection.class)
                .list();
    }

    private static SqlArrayValue arrayOf(Collection<UUID> ids) {
        return new SqlArrayValue("uuid", ids.toArray());
    }
}
