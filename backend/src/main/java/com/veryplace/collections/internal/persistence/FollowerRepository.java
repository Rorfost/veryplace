package com.veryplace.collections.internal.persistence;

import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Who follows which collection. Nobody learns who it is, also not the owner. */
@Repository
@RequiredArgsConstructor
public class FollowerRepository {

    private static final String COLUMNS =
            "f.id, f.collection_id, f.account_id, f.link_id, f.followed_at, f.told_until, f.stop_key";

    private final JdbcClient jdbc;

    /**
     * Who follows already stays like this, and only the link is the new one.
     *
     * @param linkId {@code null} for somebody in the list of people
     */
    public void add(UUID collectionId, UUID accountId, UUID linkId, String stopKey) {
        jdbc.sql("""
                        INSERT INTO collection_followers (collection_id, account_id, link_id, stop_key)
                        VALUES (:collectionId, :accountId, :linkId, :stopKey)
                        ON CONFLICT (collection_id, account_id) DO UPDATE SET link_id = EXCLUDED.link_id
                        """)
                .param("collectionId", collectionId)
                .param("accountId", accountId)
                .param("linkId", linkId, Types.OTHER)
                .param("stopKey", stopKey)
                .update();
    }

    public void remove(UUID collectionId, UUID accountId) {
        jdbc.sql("DELETE FROM collection_followers WHERE collection_id = ? AND account_id = ?")
                .params(collectionId, accountId)
                .update();
    }

    public void removeWithKey(String stopKey) {
        jdbc.sql("DELETE FROM collection_followers WHERE stop_key = ?")
                .param(stopKey)
                .update();
    }

    public boolean isFollowing(UUID collectionId, UUID accountId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM collection_followers WHERE collection_id = ? AND account_id = ?)")
                .params(collectionId, accountId)
                .query(Boolean.class)
                .single();
    }

    public int count(UUID collectionId) {
        return jdbc.sql("SELECT count(*) FROM collection_followers WHERE collection_id = ?")
                .param(collectionId)
                .query(Integer.class)
                .single();
    }

    public List<Follower> findOf(UUID accountId) {
        return jdbc.sql("SELECT %s FROM collection_followers f WHERE f.account_id = ? ORDER BY f.id".formatted(COLUMNS))
                .param(accountId)
                .query(Follower.class)
                .list();
    }

    public Optional<Follower> findById(UUID id) {
        return jdbc.sql("SELECT %s FROM collection_followers f WHERE f.id = ?".formatted(COLUMNS))
                .param(id)
                .query(Follower.class)
                .optional();
    }

    /**
     * Who may have something new to read. Private things and the own changes do not count.
     *
     * @param lastEmailBefore everybody gets only one email in this time
     */
    public List<UUID> findWithNews(Instant lastEmailBefore, int max) {
        return jdbc.sql("""
                        SELECT f.id
                        FROM collection_followers f JOIN collections c ON c.id = f.collection_id
                        WHERE c.deleted_at IS NULL
                            AND (f.last_email_at IS NULL OR f.last_email_at < :lastEmailBefore)
                            AND EXISTS (
                                SELECT 1 FROM collection_things p
                                WHERE p.collection_id = f.collection_id
                                    AND NOT p.is_private
                                    AND p.news_at > f.told_until
                                    AND p.news_by IS DISTINCT FROM f.account_id)
                        ORDER BY f.told_until, f.id LIMIT :max
                        """)
                .param("lastEmailBefore", Timestamp.from(lastEmailBefore))
                .param("max", max)
                .query(UUID.class)
                .list();
    }

    /** @param withEmail false when there was nothing to say */
    public void markAsTold(UUID id, Instant until, boolean withEmail) {
        jdbc.sql("""
                        UPDATE collection_followers
                        SET told_until = :until, last_email_at = CASE WHEN :withEmail THEN :until ELSE last_email_at END
                        WHERE id = :id
                        """)
                .param("until", Timestamp.from(until))
                .param("withEmail", withEmail)
                .param("id", id)
                .update();
    }
}
