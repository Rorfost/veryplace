package com.veryplace.access.internal.persistence;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

/** Which person has which right. Every question names the owner, so a thing with the same ID of somebody else never counts. */
@Repository
@RequiredArgsConstructor
public class AccessPeopleRepository {

    private static final String THING = "owner_id = :ownerId AND kind = :kind AND item_id = :itemId";

    private final JdbcClient jdbc;

    /** Lets only one transaction at a time change the people of a thing. The lock ends with the transaction. */
    public void lock(UUID itemId) {
        jdbc.sql("SELECT 1 FROM pg_advisory_xact_lock(hashtextextended('access ' || ?, 0))")
                .param(itemId.toString())
                .query(Integer.class)
                .single();
    }

    /** In the order in which they came. */
    public List<AccessPerson> findPeople(UUID ownerId, AccessKind kind, UUID itemId) {
        return start(
                        "SELECT id, account_id, access_right AS right, given_at FROM access_people WHERE %s ORDER BY given_at, id"
                                .formatted(THING),
                        ownerId,
                        kind,
                        itemId)
                .query(AccessPerson.class)
                .list();
    }

    public Optional<Right> findRight(UUID accountId, UUID ownerId, AccessKind kind, UUID itemId) {
        return start(
                        "SELECT access_right FROM access_people WHERE account_id = :accountId AND " + THING,
                        ownerId,
                        kind,
                        itemId)
                .param("accountId", accountId)
                .query(Right.class)
                .optional();
    }

    /** The rights in some collections of one owner. In no order. */
    public List<Right> findRightsInCollections(UUID accountId, UUID ownerId, Collection<UUID> collectionIds) {
        return jdbc.sql("""
                        SELECT access_right FROM access_people
                        WHERE account_id = ? AND owner_id = ? AND kind = 'COLLECTION' AND item_id = ANY(?)
                        """)
                .params(accountId, ownerId, new SqlArrayValue("uuid", collectionIds.toArray()))
                .query(Right.class)
                .list();
    }

    /** A person who is in the list already gets the new right. */
    public void save(UUID accountId, UUID ownerId, AccessKind kind, UUID itemId, Right right) {
        start("""
                        INSERT INTO access_people (kind, item_id, owner_id, account_id, access_right)
                        VALUES (:kind, :itemId, :ownerId, :accountId, :right)
                        ON CONFLICT (account_id, owner_id, kind, item_id) DO UPDATE SET access_right = :right
                        """, ownerId, kind, itemId)
                .param("accountId", accountId)
                .param("right", right.name())
                .update();
    }

    public void delete(UUID accountId, UUID ownerId, AccessKind kind, UUID itemId) {
        start("DELETE FROM access_people WHERE account_id = :accountId AND " + THING, ownerId, kind, itemId)
                .param("accountId", accountId)
                .update();
    }

    /** For things that are gone for good. */
    public void deleteAllOf(UUID ownerId, Collection<UUID> itemIds) {
        jdbc.sql("DELETE FROM access_people WHERE owner_id = ? AND item_id = ANY(?)")
                .params(ownerId, new SqlArrayValue("uuid", itemIds.toArray()))
                .update();
    }

    private JdbcClient.StatementSpec start(String sql, UUID ownerId, AccessKind kind, UUID itemId) {
        return jdbc.sql(sql)
                .param("ownerId", ownerId)
                .param("kind", kind.name())
                .param("itemId", itemId);
    }
}
