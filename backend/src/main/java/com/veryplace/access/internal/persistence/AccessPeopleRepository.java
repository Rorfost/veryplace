package com.veryplace.access.internal.persistence;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.access.SharedByOwner;
import com.veryplace.account.Account;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

/**
 * Which person has which right. Every question names the owner, so a thing with the same ID of somebody else never counts.
 *
 * <p>An invitation by email fits an account when its confirmed email is the same. {@link Account} always has the confirmed
 * one.
 */
@Repository
@RequiredArgsConstructor
public class AccessPeopleRepository {

    private static final String COLUMNS =
            "id, kind, item_id, owner_id, account_id, email, access_right AS right, came_with_link, given_at, opened_at";

    private static final String THING = "owner_id = :ownerId AND kind = :kind AND item_id = :itemId";

    /** The owner also sees an invitation that somebody said no to. Otherwise the owner would learn about the account. */
    private static final String VISIBLE_TO_OWNER = "(ended_by IS NULL OR (ended_by = 'PERSON' AND email IS NOT NULL))";

    /** What a person has now. */
    private static final String MINE = """
            (account_id = :accountId OR email = lower(:email))
            AND ended_by IS NULL
            AND NOT EXISTS (
                SELECT 1 FROM access_blocks b WHERE b.account_id = :accountId AND b.blocked_id = p.owner_id)
            AND NOT EXISTS (
                SELECT 1 FROM access_closed c
                WHERE c.owner_id = p.owner_id AND c.kind = p.kind AND c.item_id = p.item_id)
            """;

    private final JdbcClient jdbc;

    /** Lets only one transaction at a time change the people of a thing. The lock ends with the transaction. */
    public void lock(UUID itemId) {
        jdbc.sql("SELECT 1 FROM pg_advisory_xact_lock(hashtextextended('access ' || ?, 0))")
                .param(itemId.toString())
                .query(Integer.class)
                .single();
    }

    /** For the owner, in the order in which they came. */
    public List<AccessPerson> findPeople(UUID ownerId, AccessKind kind, UUID itemId) {
        return start(
                        "SELECT %s FROM access_people WHERE %s AND %s ORDER BY given_at, id"
                                .formatted(COLUMNS, THING, VISIBLE_TO_OWNER),
                        ownerId,
                        kind,
                        itemId)
                .query(AccessPerson.class)
                .list();
    }

    public Optional<AccessPerson> findById(UUID id) {
        return jdbc.sql("SELECT %s FROM access_people WHERE id = ?".formatted(COLUMNS))
                .param(id)
                .query(AccessPerson.class)
                .optional();
    }

    /** The rights of this person to a thing, directly and through collections of the same owner. In no order. */
    public List<AccessPerson> findRights(
            Account person, UUID ownerId, AccessKind kind, UUID itemId, Collection<UUID> collectionIds) {
        return start("""
                        SELECT %s FROM access_people p
                        WHERE owner_id = :ownerId
                            AND ((kind = :kind AND item_id = :itemId)
                                OR (kind = 'COLLECTION' AND item_id = ANY(:collectionIds)))
                            AND %s
                        """.formatted(COLUMNS, MINE), ownerId, kind, itemId)
                .param("collectionIds", new SqlArrayValue("uuid", collectionIds.toArray()))
                .param("accountId", person.id())
                .param("email", person.email())
                .query(AccessPerson.class)
                .list();
    }

    /**
     * What other people share with this person. The newest is first.
     *
     * @param after the last one of the page before, or {@code null} for the first page
     */
    public List<AccessPerson> findSharedWith(Account person, UUID after, int max) {
        return jdbc.sql("""
                        SELECT %s FROM access_people p
                        WHERE %s
                            AND (:after::uuid IS NULL
                                OR (given_at, id) < (SELECT a.given_at, a.id FROM access_people a WHERE a.id = :after::uuid))
                        ORDER BY given_at DESC, id DESC
                        LIMIT :max
                        """.formatted(COLUMNS, MINE))
                .param("accountId", person.id())
                .param("email", person.email())
                .param("after", after)
                .param("max", max)
                .query(AccessPerson.class)
                .list();
    }

    /**
     * The accounts with their places in the list. Without somebody who blocked the owner, and nobody at all for a closed
     * thing.
     */
    public Map<UUID, UUID> findAccountsIn(UUID ownerId, AccessKind kind, UUID itemId) {
        return start("""
                        SELECT account_id, id FROM access_people p
                        WHERE %s
                            AND account_id IS NOT NULL
                            AND ended_by IS NULL
                            AND NOT EXISTS (
                                SELECT 1 FROM access_blocks b
                                WHERE b.account_id = p.account_id AND b.blocked_id = p.owner_id)
                            AND NOT EXISTS (
                                SELECT 1 FROM access_closed c
                                WHERE c.owner_id = p.owner_id AND c.kind = p.kind AND c.item_id = p.item_id)
                        """.formatted(THING), ownerId, kind, itemId)
                .query((row, _) -> Map.entry(row.getObject(1, UUID.class), row.getObject(2, UUID.class)))
                .list()
                .stream()
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    public Set<UUID> findRemoved(UUID ownerId, AccessKind kind, UUID itemId) {
        return start(
                        "SELECT account_id FROM access_people WHERE account_id IS NOT NULL AND ended_by = 'OWNER' AND "
                                + THING,
                        ownerId,
                        kind,
                        itemId)
                .query(UUID.class)
                .set();
    }

    /** What this person has to exactly this thing, and not through a collection. */
    public Optional<AccessPerson> findRight(Account person, AccessKind kind, UUID itemId) {
        return jdbc.sql("""
                        SELECT %s FROM access_people p WHERE kind = :kind AND item_id = :itemId AND %s
                        ORDER BY account_id NULLS LAST LIMIT 1
                        """.formatted(COLUMNS, MINE))
                .param("kind", kind.name())
                .param("itemId", itemId)
                .param("accountId", person.id())
                .param("email", person.email())
                .query(AccessPerson.class)
                .optional();
    }

    /** Also finds one that ended, so the person can bring it back. */
    public Optional<AccessPerson> findOfPerson(Account person, UUID id) {
        return jdbc.sql("SELECT %s FROM access_people WHERE id = ? AND (account_id = ? OR email = lower(?))"
                        .formatted(COLUMNS))
                .params(id, person.id(), person.email())
                .query(AccessPerson.class)
                .optional();
    }

    /** The things that this owner shares with people. In no order. */
    public List<SharedByOwner> findSharedBy(UUID ownerId) {
        return jdbc.sql("""
                        SELECT kind, item_id, count(*) AS people, max(given_at) AS shared_at
                        FROM access_people WHERE owner_id = ? AND %s GROUP BY kind, item_id
                        """.formatted(VISIBLE_TO_OWNER))
                .param(ownerId)
                .query(SharedByOwner.class)
                .list();
    }

    /** Somebody who is in the lists of two things counts once. */
    public int countPeople(UUID ownerId, Collection<UUID> itemIds) {
        return jdbc.sql("""
                        SELECT count(DISTINCT coalesce(account_id::text, email)) FROM access_people
                        WHERE owner_id = :ownerId AND item_id = ANY(:itemIds) AND %s
                        """.formatted(VISIBLE_TO_OWNER))
                .param("ownerId", ownerId)
                .param("itemIds", new SqlArrayValue("uuid", itemIds.toArray()))
                .query(Integer.class)
                .single();
    }

    /** The things of this kind that somebody in their list can open now. */
    public Set<UUID> findOpenForPeople(UUID ownerId, AccessKind kind) {
        return jdbc.sql("""
                        SELECT DISTINCT item_id FROM access_people WHERE owner_id = ? AND %s AND kind = ?
                        EXCEPT
                        SELECT item_id FROM access_closed WHERE owner_id = ? AND kind = ?
                        """.formatted(VISIBLE_TO_OWNER))
                .params(ownerId, kind.name(), ownerId, kind.name())
                .query(UUID.class)
                .set();
    }

    /** A person who is in the list already gets the new right. Somebody who was removed comes back. */
    public UUID savePerson(UUID accountId, UUID ownerId, AccessKind kind, UUID itemId, Right right) {
        return save("account_id", accountId, ownerId, kind, itemId, right);
    }

    /** The same for an email. The first day counts for its end, also after a new right. */
    public UUID saveEmail(String email, UUID ownerId, AccessKind kind, UUID itemId, Right right) {
        return save("email", email, ownerId, kind, itemId, right);
    }

    private UUID save(String column, Object who, UUID ownerId, AccessKind kind, UUID itemId, Right right) {
        return start("""
                        INSERT INTO access_people AS p (kind, item_id, owner_id, %1$s, access_right)
                        VALUES (:kind, :itemId, :ownerId, :who, :right)
                        ON CONFLICT (%1$s, owner_id, kind, item_id) DO UPDATE SET
                            access_right = :right,
                            ended_by = NULL,
                            opened_at = CASE WHEN p.ended_by IS NULL THEN p.opened_at END
                        RETURNING id
                        """.formatted(column), ownerId, kind, itemId)
                .param("who", who)
                .param("right", right.name())
                .query(UUID.class)
                .single();
    }

    /**
     * For somebody who opened a link with "Can edit". A right that this person has already never gets lower.
     *
     * @return false when the owner removed this person before
     */
    public boolean join(UUID accountId, UUID ownerId, AccessKind kind, UUID itemId) {
        return start("""
                        INSERT INTO access_people AS p
                            (kind, item_id, owner_id, account_id, access_right, came_with_link, opened_at)
                        VALUES (:kind, :itemId, :ownerId, :accountId, 'EDIT', TRUE, now())
                        ON CONFLICT (account_id, owner_id, kind, item_id) DO UPDATE SET
                            access_right = 'EDIT', ended_by = NULL
                        WHERE p.ended_by IS DISTINCT FROM 'OWNER'
                        """, ownerId, kind, itemId).param("accountId", accountId).update() == 1;
    }

    public void changeRight(UUID id, Right right) {
        jdbc.sql("UPDATE access_people SET access_right = ? WHERE id = ?")
                .params(right.name(), id)
                .update();
    }

    public void endByOwner(UUID id) {
        jdbc.sql("UPDATE access_people SET ended_by = 'OWNER' WHERE id = ?")
                .param(id)
                .update();
    }

    public void endByPerson(UUID id) {
        jdbc.sql("UPDATE access_people SET ended_by = 'PERSON' WHERE id = ? AND ended_by IS NULL")
                .param(id)
                .update();
    }

    /** @return false when it did not end in this way */
    public boolean bringBackByOwner(UUID ownerId, AccessKind kind, UUID itemId, UUID id) {
        return start(
                                "UPDATE access_people SET ended_by = NULL WHERE id = :id AND ended_by = 'OWNER' AND "
                                        + THING,
                                ownerId,
                                kind,
                                itemId)
                        .param("id", id)
                        .update()
                == 1;
    }

    public void bringBackByPerson(UUID id) {
        jdbc.sql("UPDATE access_people SET ended_by = NULL WHERE id = ? AND ended_by = 'PERSON'")
                .param(id)
                .update();
    }

    /** An invitation by email belongs to an account from now on, and we forget the email. */
    public void changeEmailToAccount(UUID id, UUID accountId) {
        jdbc.sql(
                        "UPDATE access_people SET account_id = ?, email = NULL, opened_at = now() WHERE id = ? AND email IS NOT NULL")
                .params(accountId, id)
                .update();
    }

    public Optional<AccessPerson> findPerson(UUID accountId, UUID ownerId, AccessKind kind, UUID itemId) {
        return start(
                        "SELECT %s FROM access_people WHERE account_id = :accountId AND ended_by IS NULL AND %s"
                                .formatted(COLUMNS, THING),
                        ownerId,
                        kind,
                        itemId)
                .param("accountId", accountId)
                .query(AccessPerson.class)
                .optional();
    }

    public void deletePerson(UUID accountId, UUID ownerId, AccessKind kind, UUID itemId) {
        start("DELETE FROM access_people WHERE account_id = :accountId AND " + THING, ownerId, kind, itemId)
                .param("accountId", accountId)
                .update();
    }

    public void markAsOpened(UUID id) {
        jdbc.sql("UPDATE access_people SET opened_at = now() WHERE id = ? AND opened_at IS NULL")
                .param(id)
                .update();
    }

    public void delete(UUID id) {
        jdbc.sql("DELETE FROM access_people WHERE id = ?").param(id).update();
    }

    /** Forgets the emails that nobody with an account used. */
    public void deleteEmailsFromBefore(Instant time) {
        jdbc.sql("DELETE FROM access_people WHERE email IS NOT NULL AND given_at < ?")
                .param(java.sql.Timestamp.from(time))
                .update();
    }

    /** For things that are gone for good. */
    public void deleteAllOf(UUID ownerId, Collection<UUID> itemIds) {
        for (String table : List.of("access_people", "access_closed")) {
            jdbc.sql("DELETE FROM %s WHERE owner_id = ? AND item_id = ANY(?)".formatted(table))
                    .params(ownerId, new SqlArrayValue("uuid", itemIds.toArray()))
                    .update();
        }
    }

    /** True when one of them shares something with the other one, or somebody shares the same thing with both. */
    public boolean haveSomethingTogether(Account person, UUID otherId) {
        return jdbc.sql("""
                        SELECT EXISTS (
                                SELECT 1 FROM access_people p
                                LEFT JOIN access_people other
                                    ON other.owner_id = p.owner_id AND other.kind = p.kind AND other.item_id = p.item_id
                                        AND other.account_id = :otherId AND other.ended_by IS NULL
                                WHERE (p.account_id = :accountId OR p.email = lower(:email))
                                    AND p.ended_by IS NULL
                                    AND (p.owner_id = :otherId OR other.id IS NOT NULL))
                            OR EXISTS (
                                SELECT 1 FROM access_people
                                WHERE owner_id = :accountId AND account_id = :otherId AND ended_by IS NULL)
                        """)
                .param("accountId", person.id())
                .param("email", person.email())
                .param("otherId", otherId)
                .query(Boolean.class)
                .single();
    }

    private JdbcClient.StatementSpec start(String sql, UUID ownerId, AccessKind kind, UUID itemId) {
        return jdbc.sql(sql)
                .param("ownerId", ownerId)
                .param("kind", kind.name())
                .param("itemId", itemId);
    }
}
