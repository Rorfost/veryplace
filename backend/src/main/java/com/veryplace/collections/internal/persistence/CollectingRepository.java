package com.veryplace.collections.internal.persistence;

import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

/** How people can add things with a link, and what they sent until the owner decides. */
@Repository
@RequiredArgsConstructor
public class CollectingRepository {

    private static final String COLUMNS =
            "id, kind, title, text, url, file_id, person_id, person_name, added_at, kept_at";

    private static final String FROM_SENDER =
            "(person_id = CAST(:accountId AS UUID) OR key_hash = CAST(:keyHash AS BYTEA))";

    private final JdbcClient jdbc;

    /** A collection that wants a message about its waiting things. */
    public record NewThingsWait(UUID collectionId, long waiting) {}

    public CollectingRules findRules(UUID collectionId) {
        return jdbc.sql(
                        "SELECT needs_login, shows_things, max_things FROM collection_collecting WHERE collection_id = ?")
                .param(collectionId)
                .query(CollectingRules.class)
                .optional()
                .orElse(CollectingRules.DEFAULT);
    }

    public void saveRules(UUID collectionId, CollectingRules rules) {
        jdbc.sql("""
                        INSERT INTO collection_collecting (collection_id, needs_login, shows_things, max_things)
                        VALUES (:collectionId, :needsLogin, :showsThings, :maxThings)
                        ON CONFLICT (collection_id) DO UPDATE
                        SET needs_login = :needsLogin, shows_things = :showsThings, max_things = :maxThings
                        """)
                .param("collectionId", collectionId)
                .param("needsLogin", rules.needsLogin())
                .param("showsThings", rules.showsThings())
                .param("maxThings", rules.maxThings())
                .update();
    }

    /** @param thing has no ID and no time yet */
    public void add(UUID collectionId, WaitingThing thing, Sender sender) {
        boolean isGuest = sender.accountId() == null;

        jdbc.sql("""
                        INSERT INTO collection_waiting_things
                            (collection_id, kind, title, text, url, file_id, person_id, person_name, key_hash)
                        VALUES (:collectionId, :kind, :title, :text, :url, :fileId, :personId, :personName, :keyHash)
                        """)
                .param("collectionId", collectionId)
                .param("kind", thing.kind().name())
                .param("title", thing.title(), Types.VARCHAR)
                .param("text", thing.text(), Types.VARCHAR)
                .param("url", thing.url(), Types.VARCHAR)
                .param("fileId", thing.fileId(), Types.OTHER)
                .param("personId", sender.accountId(), Types.OTHER)
                .param("personName", isGuest ? sender.name() : null, Types.VARCHAR)
                .param("keyHash", isGuest ? sender.keyHash() : null, Types.BINARY)
                .update();
    }

    /** The oldest is first. Without the ones that the owner kept. */
    public List<WaitingThing> findWaiting(UUID collectionId) {
        return jdbc.sql(
                        "SELECT %s FROM collection_waiting_things WHERE collection_id = ? AND kept_at IS NULL ORDER BY id"
                                .formatted(COLUMNS))
                .param(collectionId)
                .query(WaitingThing.class)
                .list();
    }

    public int countWaiting(UUID collectionId) {
        return jdbc.sql("SELECT count(*) FROM collection_waiting_things WHERE collection_id = ? AND kept_at IS NULL")
                .param(collectionId)
                .query(Integer.class)
                .single();
    }

    /** How many different people added something, also when the owner kept it already. */
    public int countPeople(UUID collectionId) {
        return jdbc.sql("""
                        SELECT count(DISTINCT coalesce(person_id::text, lower(person_name)))
                        FROM collection_waiting_things WHERE collection_id = ?
                        """).param(collectionId).query(Integer.class).single();
    }

    /** Everything that this person sent, also what the owner kept already. The newest is first. */
    public List<WaitingThing> findFrom(UUID collectionId, Sender sender) {
        return jdbc.sql(
                        "SELECT %s FROM collection_waiting_things WHERE collection_id = :collectionId AND %s ORDER BY id DESC"
                                .formatted(COLUMNS, FROM_SENDER))
                .param("collectionId", collectionId)
                .param("accountId", sender.accountId(), Types.OTHER)
                .param("keyHash", sender.keyHash(), Types.BINARY)
                .query(WaitingThing.class)
                .list();
    }

    /** What this account sent to anybody and what nobody kept yet. */
    public List<WaitingThing> findAllFrom(UUID accountId) {
        return jdbc.sql("SELECT %s FROM collection_waiting_things WHERE person_id = ? AND kept_at IS NULL ORDER BY id"
                        .formatted(COLUMNS))
                .param(accountId)
                .query(WaitingThing.class)
                .list();
    }

    /** The words are in the new thing now. The person only sees that it arrived. */
    public void markAsKept(UUID id) {
        jdbc.sql("""
                        UPDATE collection_waiting_things
                        SET kept_at = now(), text = NULL, url = NULL
                        WHERE id = ?
                        """).param(id).update();
    }

    public void delete(UUID collectionId, Collection<UUID> ids) {
        jdbc.sql("DELETE FROM collection_waiting_things WHERE collection_id = ? AND kept_at IS NULL AND id = ANY(?)")
                .params(collectionId, new SqlArrayValue("uuid", ids.toArray()))
                .update();
    }

    public void deleteFromBefore(Instant time) {
        jdbc.sql("DELETE FROM collection_waiting_things WHERE added_at < ?")
                .param(Timestamp.from(time))
                .update();
    }

    /**
     * Owners with waiting things that they do not know yet.
     *
     * @param sentBefore newer things wait for the next time, because somebody may send more right now
     * @param emailedBefore an owner who got a message after this waits too
     */
    public List<UUID> findOwnersToTell(Instant sentBefore, Instant emailedBefore, int max) {
        return jdbc.sql("""
                        SELECT c.account_id
                        FROM collections c JOIN collection_collecting r ON r.collection_id = c.id
                        WHERE c.deleted_at IS NULL
                        GROUP BY c.account_id
                        HAVING COALESCE(max(r.emailed_at) < :emailedBefore, TRUE)
                            AND bool_or(EXISTS (
                                SELECT 1 FROM collection_waiting_things w
                                WHERE w.collection_id = c.id
                                    AND w.kept_at IS NULL
                                    AND w.added_at < :sentBefore
                                    AND (r.emailed_at IS NULL OR w.added_at > r.emailed_at)))
                        LIMIT :max
                        """)
                .param("sentBefore", Timestamp.from(sentBefore))
                .param("emailedBefore", Timestamp.from(emailedBefore))
                .param("max", max)
                .query(UUID.class)
                .list();
    }

    /** All collections of this owner in which something waits. */
    public List<NewThingsWait> findWaitingOf(UUID ownerId) {
        return jdbc.sql("""
                        SELECT c.id AS collection_id, count(*) AS waiting
                        FROM collections c JOIN collection_waiting_things w ON w.collection_id = c.id
                        WHERE c.account_id = ? AND c.deleted_at IS NULL AND w.kept_at IS NULL
                        GROUP BY c.id
                        ORDER BY max(w.added_at) DESC
                        """).param(ownerId).query(NewThingsWait.class).list();
    }

    public void rememberEmail(UUID ownerId, Instant now) {
        jdbc.sql("""
                        UPDATE collection_collecting SET emailed_at = ?
                        WHERE collection_id IN (SELECT id FROM collections WHERE account_id = ?)
                        """).params(Timestamp.from(now), ownerId).update();
    }
}
