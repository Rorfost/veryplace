package com.veryplace.community.internal.persistence;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Who follows whom. */
@Repository
@RequiredArgsConstructor
public class PeopleFollowerRepository {

    private final JdbcClient jdbc;

    /** Does nothing when the person follows already. */
    public void add(UUID accountId, UUID followedId) {
        jdbc.sql("INSERT INTO people_followers (account_id, followed_id) VALUES (?, ?) ON CONFLICT DO NOTHING")
                .params(accountId, followedId)
                .update();
    }

    public void remove(UUID accountId, UUID followedId) {
        jdbc.sql("DELETE FROM people_followers WHERE account_id = ? AND followed_id = ?")
                .params(accountId, followedId)
                .update();
    }

    /** @return false when this is not a follower of the user */
    public boolean removeFollower(UUID followedId, UUID id) {
        return jdbc.sql("DELETE FROM people_followers WHERE id = ? AND followed_id = ?")
                        .params(id, followedId)
                        .update()
                == 1;
    }

    public boolean isFollowing(UUID accountId, UUID followedId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM people_followers WHERE account_id = ? AND followed_id = ?)")
                .params(accountId, followedId)
                .query(Boolean.class)
                .single();
    }

    public int countFollowers(UUID accountId) {
        return count("followed_id", accountId);
    }

    public int countFollowed(UUID accountId) {
        return count("account_id", accountId);
    }

    private int count(String column, UUID accountId) {
        return jdbc.sql("SELECT count(*) FROM people_followers WHERE %s = ?".formatted(column))
                .param(accountId)
                .query(Integer.class)
                .single();
    }

    public Set<UUID> findFollowedIds(UUID accountId) {
        return Set.copyOf(jdbc.sql("SELECT followed_id FROM people_followers WHERE account_id = ?")
                .param(accountId)
                .query(UUID.class)
                .list());
    }

    /**
     * Who follows this user. The newest is first.
     *
     * @param before the last one of the page before. {@code null} for the first page
     */
    public List<Follow> findFollowers(UUID accountId, UUID before, int max) {
        return find("followed_id", accountId, before, max);
    }

    /** Whom this user follows. The newest is first. */
    public List<Follow> findFollowed(UUID accountId, UUID before, int max) {
        return find("account_id", accountId, before, max);
    }

    private List<Follow> find(String column, UUID accountId, UUID before, int max) {
        return jdbc.sql("""
                        SELECT id, account_id, followed_id, followed_at FROM people_followers
                        WHERE %s = :accountId AND (CAST(:before AS UUID) IS NULL OR id < :before)
                        ORDER BY id DESC
                        LIMIT :max
                        """.formatted(column))
                .param("accountId", accountId)
                .param("before", before)
                .param("max", max)
                .query(Follow.class)
                .list();
    }
}
