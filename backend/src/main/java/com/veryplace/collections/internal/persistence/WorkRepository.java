package com.veryplace.collections.internal.persistence;

import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

/**
 * Who does what in collections. Nothing here says if a person can still open the collection, or if the thing is still in it.
 */
@Repository
@RequiredArgsConstructor
public class WorkRepository {

    private static final String COLUMNS =
            "w.id, w.collection_id, w.place_id, w.account_id, w.link_id, w.given_by, w.note,"
                    + " w.state, w.answer, w.remind_at, w.taken_at, w.done_at";

    private final JdbcClient jdbc;

    /** Only one person at a time can take the last place. The lock ends with the transaction. */
    public void lock(UUID placeId) {
        jdbc.sql("SELECT 1 FROM pg_advisory_xact_lock(hashtextextended('work ' || ?, 0))")
                .param(placeId.toString())
                .query(Integer.class)
                .single();
    }

    public WorkRules findRules(UUID collectionId) {
        return jdbc.sql("SELECT taking, checks_work, tells_work_done AS tells_done FROM collections WHERE id = ?")
                .param(collectionId)
                .query(WorkRules.class)
                .single();
    }

    public void saveRules(UUID collectionId, WorkRules rules) {
        jdbc.sql("""
                        UPDATE collections SET
                            taking = :taking,
                            checks_work = :checksWork,
                            tells_work_done = :tellsDone,
                            work_told_at = CASE WHEN tells_work_done THEN work_told_at ELSE now() END
                        WHERE id = :collectionId
                        """)
                .param("taking", rules.taking().name())
                .param("checksWork", rules.checksWork())
                .param("tellsDone", rules.tellsDone())
                .param("collectionId", collectionId)
                .update();
    }

    public List<WorkPlace> findPlaces(UUID collectionId) {
        return jdbc.sql("SELECT place_id, places, until_day FROM collection_work_places WHERE collection_id = ?")
                .param(collectionId)
                .query(WorkPlace.class)
                .list();
    }

    public void savePlace(UUID collectionId, WorkPlace place) {
        jdbc.sql("""
                        INSERT INTO collection_work_places (place_id, collection_id, places, until_day)
                        VALUES (:placeId, :collectionId, :places, :untilDay)
                        ON CONFLICT (place_id) DO UPDATE SET places = :places, until_day = :untilDay
                        """)
                .param("placeId", place.placeId())
                .param("collectionId", collectionId)
                .param("places", place.places())
                .param("untilDay", place.untilDay(), Types.DATE)
                .update();
    }

    /** The first one who took something comes first. */
    public List<Work> findIn(UUID collectionId) {
        return jdbc.sql("SELECT %s FROM collection_work w WHERE w.collection_id = ? ORDER BY w.taken_at, w.id"
                        .formatted(COLUMNS))
                .param(collectionId)
                .query(Work.class)
                .list();
    }

    public Optional<Work> find(UUID id) {
        return jdbc.sql("SELECT %s FROM collection_work w WHERE w.id = ?".formatted(COLUMNS))
                .param(id)
                .query(Work.class)
                .optional();
    }

    /** Without collections in the trash. The newest is first. */
    public List<Work> findOf(UUID accountId) {
        return jdbc.sql("""
                        SELECT %s FROM collection_work w JOIN collections c ON c.id = w.collection_id
                        WHERE w.account_id = ? AND c.deleted_at IS NULL ORDER BY w.taken_at DESC, w.id DESC
                        """.formatted(COLUMNS))
                .param(accountId)
                .query(Work.class)
                .list();
    }

    /** Does nothing when this person has the thing already. */
    public void add(UUID collectionId, UUID placeId, UUID accountId, UUID linkId, UUID givenBy, String note) {
        jdbc.sql("""
                        INSERT INTO collection_work (collection_id, place_id, account_id, link_id, given_by, note)
                        VALUES (:collectionId, :placeId, :accountId, :linkId, :givenBy, :note)
                        ON CONFLICT DO NOTHING
                        """)
                .param("collectionId", collectionId)
                .param("placeId", placeId)
                .param("accountId", accountId)
                .param("linkId", linkId, Types.OTHER)
                .param("givenBy", givenBy, Types.OTHER)
                .param("note", note, Types.VARCHAR)
                .update();
    }

    /** @param answer {@code null} for no words */
    public void changeState(UUID id, WorkState state, String answer) {
        jdbc.sql("""
                        UPDATE collection_work SET
                            state = :state,
                            answer = :answer,
                            done_at = CASE WHEN :state = 'TAKEN' THEN NULL ELSE coalesce(done_at, now()) END,
                            remind_at = CASE WHEN :state = 'TAKEN' THEN remind_at END
                        WHERE id = :id
                        """)
                .param("state", state.name())
                .param("answer", answer, Types.VARCHAR)
                .param("id", id)
                .update();
    }

    /** @param remindAt {@code null} for no reminder */
    public void changeReminder(UUID id, Instant remindAt) {
        jdbc.sql("UPDATE collection_work SET remind_at = :remindAt WHERE id = :id")
                .param(
                        "remindAt",
                        remindAt == null ? null : remindAt.atOffset(ZoneOffset.UTC),
                        Types.TIMESTAMP_WITH_TIMEZONE)
                .param("id", id)
                .update();
    }

    public void delete(Collection<UUID> ids) {
        jdbc.sql("DELETE FROM collection_work WHERE id = ANY(?)")
                .param(new SqlArrayValue("uuid", ids.toArray()))
                .update();
    }

    public void deleteAllIn(UUID collectionId) {
        jdbc.sql("DELETE FROM collection_work WHERE collection_id = ?")
                .param(collectionId)
                .update();
    }

    /** The account is gone for good. Open things are free again, and finished ones stay without a name. */
    public void forgetPerson(UUID accountId) {
        jdbc.sql("DELETE FROM collection_work WHERE account_id = ? AND state = 'TAKEN'")
                .param(accountId)
                .update();
        jdbc.sql("UPDATE collection_work SET account_id = gen_random_uuid(), remind_at = NULL WHERE account_id = ?")
                .param(accountId)
                .update();
    }

    /** For things that nobody can bring back anymore. */
    public void deleteWithoutPlace() {
        for (String table : List.of("collection_work", "collection_work_places")) {
            jdbc.sql("""
                            DELETE FROM %s w
                            WHERE NOT EXISTS (SELECT 1 FROM collection_things p WHERE p.id = w.place_id)
                                AND NOT EXISTS (SELECT 1 FROM collection_history h WHERE h.place_id = w.place_id)
                            """.formatted(table)).update();
        }
    }

    // Emails

    /** People who got work before this time and do not know it yet. */
    public List<UUID> findPeopleToTell(Instant givenBefore, int max) {
        return jdbc.sql("""
                        SELECT DISTINCT account_id FROM collection_work
                        WHERE given_by IS NOT NULL AND emailed_at IS NULL AND state = 'TAKEN' AND taken_at < ? LIMIT ?
                        """)
                .params(Timestamp.from(givenBefore), max)
                .query(UUID.class)
                .list();
    }

    public List<Work> findNotTold(UUID accountId) {
        return jdbc.sql("""
                        SELECT %s FROM collection_work w
                        WHERE w.account_id = ? AND w.given_by IS NOT NULL AND w.emailed_at IS NULL AND w.state = 'TAKEN'
                        """.formatted(COLUMNS))
                .param(accountId)
                .query(Work.class)
                .list();
    }

    public void markAsTold(Collection<UUID> ids) {
        jdbc.sql("UPDATE collection_work SET emailed_at = now() WHERE id = ANY(?)")
                .param(new SqlArrayValue("uuid", ids.toArray()))
                .update();
    }

    public List<UUID> findPeopleToRemind(Instant now, int max) {
        return jdbc.sql("SELECT DISTINCT account_id FROM collection_work WHERE remind_at <= ? LIMIT ?")
                .params(Timestamp.from(now), max)
                .query(UUID.class)
                .list();
    }

    /** Collections that want the daily email. In a secret one, the owner must not know that something is finished. */
    public List<UUID> findOwnersOfFinished(Instant toldBefore, int max) {
        return jdbc.sql("""
                        SELECT DISTINCT c.account_id FROM collections c
                        WHERE %s AND NOT EXISTS (
                            SELECT 1 FROM collections o
                            WHERE o.account_id = c.account_id AND o.tells_work_done AND o.work_told_at >= :toldBefore)
                        LIMIT :max
                        """.formatted(HAS_FINISHED))
                .param("toldBefore", Timestamp.from(toldBefore))
                .param("max", max)
                .query(UUID.class)
                .list();
    }

    private static final String HAS_FINISHED = """
            c.tells_work_done
                AND c.taking NOT IN ('SECRET', 'SECRET_COUNT')
                AND c.deleted_at IS NULL
                AND EXISTS (
                    SELECT 1 FROM collection_work w
                    WHERE w.collection_id = c.id AND w.account_id <> c.account_id
                        AND w.done_at > coalesce(c.work_told_at, c.created_at))
            """;

    public List<FinishedWork> findFinishedOf(UUID ownerId) {
        return jdbc.sql("""
                        SELECT c.id AS collection_id, count(*) AS finished
                        FROM collections c JOIN collection_work w ON w.collection_id = c.id
                        WHERE c.account_id = ? AND w.account_id <> c.account_id
                            AND w.done_at > coalesce(c.work_told_at, c.created_at) AND %s
                        GROUP BY c.id ORDER BY c.id
                        """.formatted(HAS_FINISHED))
                .param(ownerId)
                .query(FinishedWork.class)
                .list();
    }

    public void rememberDailyEmail(UUID ownerId, Instant now) {
        jdbc.sql("UPDATE collections SET work_told_at = ? WHERE account_id = ? AND tells_work_done")
                .params(Timestamp.from(now), ownerId)
                .update();
    }

    public record FinishedWork(UUID collectionId, long finished) {}
}
