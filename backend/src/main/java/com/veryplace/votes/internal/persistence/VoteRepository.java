package com.veryplace.votes.internal.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Repository
@RequiredArgsConstructor
public class VoteRepository {

    private static final TypeReference<Map<UUID, Choice>> CHOICES = new TypeReference<>() {};
    private static final TypeReference<Map<UUID, Map<Choice, Integer>>> NUMBERS = new TypeReference<>() {};

    private final JdbcClient jdbc;
    private final JsonMapper json;

    /** The newest is first. */
    public List<Vote> findIn(UUID collectionId) {
        return jdbc.sql("SELECT * FROM votes WHERE collection_id = ? AND deleted_at IS NULL ORDER BY id DESC")
                .param(collectionId)
                .query(this::toVote)
                .list();
    }

    public Optional<Vote> find(UUID voteId) {
        return jdbc.sql("SELECT * FROM votes WHERE id = ? AND deleted_at IS NULL")
                .param(voteId)
                .query(this::toVote)
                .optional();
    }

    /** Everything that changes a vote waits for its turn here, so nobody votes at the moment of the end. */
    public Optional<Vote> findAndLock(UUID voteId) {
        return jdbc.sql("SELECT * FROM votes WHERE id = ? AND deleted_at IS NULL FOR UPDATE")
                .param(voteId)
                .query(this::toVote)
                .optional();
    }

    public List<Vote> findAllOf(UUID ownerId) {
        return jdbc.sql("""
                        SELECT v.* FROM votes v JOIN collections c ON c.id = v.collection_id
                        WHERE v.account_id = ? AND v.deleted_at IS NULL AND c.deleted_at IS NULL ORDER BY v.id
                        """).param(ownerId).query(this::toVote).list();
    }

    public int countIn(UUID collectionId) {
        return jdbc.sql("SELECT count(*) FROM votes WHERE collection_id = ? AND deleted_at IS NULL")
                .param(collectionId)
                .query(Integer.class)
                .single();
    }

    /**
     * @param startedBy {@code null} for the owner
     * @param sectionId {@code null} for the whole collection, and for a question
     */
    public UUID add(
            UUID ownerId,
            UUID collectionId,
            UUID startedBy,
            VoteAbout about,
            UUID sectionId,
            VoteWay way,
            int maxChoices,
            VoteRules rules) {
        return withRules(jdbc.sql("""
                                INSERT INTO votes
                                    (account_id, collection_id, started_by, about, section_id, way, max_choices,
                                        question, ends_at, shows_names, shows_result, visitors_see_result, only_people,
                                        people_add_answers)
                                VALUES (:ownerId, :collectionId, :startedBy, :about, :sectionId, :way, :maxChoices,
                                    :question, :endsAt, :showsNames, :showsResult, :visitorsSeeResult, :onlyPeople,
                                    :peopleAddAnswers)
                                RETURNING id
                                """), rules)
                .param("ownerId", ownerId)
                .param("collectionId", collectionId)
                .param("startedBy", startedBy, Types.OTHER)
                .param("about", about.name())
                .param("sectionId", sectionId, Types.OTHER)
                .param("way", way.name())
                .param("maxChoices", maxChoices)
                .query(UUID.class)
                .single();
    }

    public void changeRules(UUID voteId, VoteRules rules) {
        withRules(jdbc.sql("""
                                UPDATE votes SET
                                    question = :question,
                                    ends_at = :endsAt,
                                    shows_names = :showsNames,
                                    shows_result = :showsResult,
                                    visitors_see_result = :visitorsSeeResult,
                                    only_people = :onlyPeople,
                                    people_add_answers = :peopleAddAnswers
                                WHERE id = :voteId
                                """), rules).param("voteId", voteId).update();
    }

    private static JdbcClient.StatementSpec withRules(JdbcClient.StatementSpec sql, VoteRules rules) {
        return sql.param("question", rules.question())
                .param("endsAt", toTimestamp(rules.endsAt()), Types.TIMESTAMP_WITH_TIMEZONE)
                .param("showsNames", rules.showsNames())
                .param("showsResult", rules.showsResult().name())
                .param("visitorsSeeResult", rules.visitorsSeeResult())
                .param("onlyPeople", rules.onlyPeople())
                .param("peopleAddAnswers", rules.peopleAddAnswers());
    }

    /** @param answerId {@code null} for no decision */
    public void choose(UUID voteId, UUID answerId) {
        jdbc.sql("UPDATE votes SET chosen_id = :answerId WHERE id = :voteId")
                .param("answerId", answerId, Types.OTHER)
                .param("voteId", voteId)
                .update();
    }

    /** @param tellsOwner the owner did not do it, so an email says it */
    public void end(UUID voteId, boolean tellsOwner) {
        jdbc.sql("UPDATE votes SET ended_at = now(), tells_end = ?, reminders_wait = FALSE WHERE id = ?")
                .params(tellsOwner, voteId)
                .update();
    }

    /** Only for a vote with names. An end that is over goes away, because it would end the vote again. */
    public void reopen(UUID voteId) {
        jdbc.sql("UPDATE votes SET ended_at = NULL, tells_end = FALSE, ends_at = NULL WHERE id = ?")
                .param(voteId)
                .update();
    }

    /** From now on, nobody can find out who chose what. */
    public void keepOnlyNumbers(UUID voteId, Map<UUID, Map<Choice, Integer>> numbers, int voters) {
        jdbc.sql("UPDATE votes SET numbers = ?::jsonb, voters = ? WHERE id = ?")
                .params(json.writeValueAsString(numbers), voters, voteId)
                .update();
        jdbc.sql("DELETE FROM vote_ballots WHERE vote_id = ?").param(voteId).update();
    }

    public void moveToTrash(UUID voteId) {
        jdbc.sql("UPDATE votes SET deleted_at = now() WHERE id = ?")
                .param(voteId)
                .update();
    }

    /** @return the collection, or empty when this owner has no such vote */
    public Optional<UUID> restore(UUID ownerId, UUID voteId, Instant oldestDeletion) {
        return jdbc.sql("""
                        UPDATE votes SET deleted_at = NULL
                        WHERE id = ? AND account_id = ? AND (deleted_at IS NULL OR deleted_at >= ?)
                        RETURNING collection_id
                        """)
                .params(voteId, ownerId, Timestamp.from(oldestDeletion))
                .query(UUID.class)
                .optional();
    }

    public List<UUID> findOldInTheTrash(Instant oldestDeletion, int max) {
        return jdbc.sql("SELECT id FROM votes WHERE deleted_at < ? ORDER BY deleted_at LIMIT ?")
                .params(Timestamp.from(oldestDeletion), max)
                .query(UUID.class)
                .list();
    }

    // Answers

    /** In the order in which they came. */
    public List<VoteAnswer> findAnswers(Collection<UUID> voteIds) {
        return jdbc.sql("SELECT id, vote_id, text, day, added_by FROM vote_answers WHERE vote_id = ANY(?) ORDER BY id")
                .param(new SqlArrayValue("uuid", voteIds.toArray()))
                .query(VoteAnswer.class)
                .list();
    }

    /**
     * @param addedBy {@code null} for the one who started the vote
     * @return false when the same answer is there already
     */
    public boolean addAnswer(UUID voteId, String text, LocalDate day, UUID addedBy) {
        return jdbc.sql("""
                                INSERT INTO vote_answers (vote_id, text, day, added_by)
                                VALUES (:voteId, :text, :day, :addedBy) ON CONFLICT DO NOTHING
                                """)
                        .param("voteId", voteId)
                        .param("text", text)
                        .param("day", day, Types.DATE)
                        .param("addedBy", addedBy, Types.OTHER)
                        .update()
                == 1;
    }

    public void deleteAnswer(UUID voteId, UUID answerId) {
        jdbc.sql("DELETE FROM vote_answers WHERE vote_id = ? AND id = ?")
                .params(voteId, answerId)
                .update();
        jdbc.sql("UPDATE votes SET chosen_id = NULL WHERE id = ? AND chosen_id = ?")
                .params(voteId, answerId)
                .update();
    }

    // What people said

    public List<Ballot> findBallots(Collection<UUID> voteIds) {
        return jdbc.sql("SELECT vote_id, account_id, link_id, choices FROM vote_ballots WHERE vote_id = ANY(?)"
                        + " ORDER BY voted_at, account_id")
                .param(new SqlArrayValue("uuid", voteIds.toArray()))
                .query(this::toBallot)
                .list();
    }

    public List<Ballot> findBallotsOf(UUID accountId) {
        return jdbc.sql("SELECT vote_id, account_id, link_id, choices FROM vote_ballots WHERE account_id = ?")
                .param(accountId)
                .query(this::toBallot)
                .list();
    }

    /** One person has one of them, so a second one takes the place of the first. */
    public void saveBallot(Ballot ballot) {
        jdbc.sql("""
                        INSERT INTO vote_ballots (vote_id, account_id, link_id, choices)
                        VALUES (:voteId, :accountId, :linkId, :choices::jsonb)
                        ON CONFLICT (vote_id, account_id) DO UPDATE SET link_id = :linkId, choices = :choices::jsonb
                        """)
                .param("voteId", ballot.voteId())
                .param("accountId", ballot.accountId())
                .param("linkId", ballot.linkId(), Types.OTHER)
                .param("choices", json.writeValueAsString(ballot.choices()))
                .update();
    }

    public void deleteBallots(UUID voteId, Collection<UUID> accountIds) {
        jdbc.sql("DELETE FROM vote_ballots WHERE vote_id = ? AND account_id = ANY(?)")
                .params(voteId, new SqlArrayValue("uuid", accountIds.toArray()))
                .update();
    }

    /**
     * The account is gone for good. With names, an open vote goes too. Every other one stays, but nothing says who it was.
     * Without names, the owner could otherwise see it in the numbers.
     */
    public void forgetVoter(UUID accountId) {
        jdbc.sql("""
                        DELETE FROM vote_ballots b USING votes v
                        WHERE v.id = b.vote_id AND b.account_id = ? AND v.shows_names AND v.ended_at IS NULL
                        """).param(accountId).update();
        jdbc.sql("UPDATE vote_ballots SET account_id = gen_random_uuid() WHERE account_id = ?")
                .param(accountId)
                .update();
    }

    // Work for the jobs

    public List<UUID> findToEnd(Instant now, int max) {
        return jdbc.sql("""
                        SELECT id FROM votes
                        WHERE ended_at IS NULL AND ends_at <= ? AND deleted_at IS NULL ORDER BY ends_at LIMIT ?
                        """).params(Timestamp.from(now), max).query(UUID.class).list();
    }

    public List<UUID> findOwnersToTell(int max) {
        return jdbc.sql("SELECT DISTINCT account_id FROM votes WHERE tells_end AND deleted_at IS NULL LIMIT ?")
                .param(max)
                .query(UUID.class)
                .list();
    }

    public List<Vote> findEndedOf(UUID ownerId) {
        return jdbc.sql("SELECT * FROM votes WHERE account_id = ? AND tells_end AND deleted_at IS NULL ORDER BY id")
                .param(ownerId)
                .query(this::toVote)
                .list();
    }

    public void markAsTold(Collection<UUID> voteIds) {
        jdbc.sql("UPDATE votes SET tells_end = FALSE WHERE id = ANY(?)")
                .param(new SqlArrayValue("uuid", voteIds.toArray()))
                .update();
    }

    public void askForReminders(UUID voteId) {
        jdbc.sql("UPDATE votes SET reminded_at = now(), reminders_wait = TRUE WHERE id = ?")
                .param(voteId)
                .update();
    }

    public List<UUID> findToRemind(int max) {
        return jdbc.sql("SELECT id FROM votes WHERE reminders_wait AND ended_at IS NULL AND deleted_at IS NULL LIMIT ?")
                .param(max)
                .query(UUID.class)
                .list();
    }

    public void finishReminders(UUID voteId) {
        jdbc.sql("UPDATE votes SET reminders_wait = FALSE WHERE id = ?")
                .param(voteId)
                .update();
    }

    private Vote toVote(ResultSet row, int number) throws SQLException {
        String numbers = row.getString("numbers");

        return new Vote(
                row.getObject("id", UUID.class),
                row.getObject("account_id", UUID.class),
                row.getObject("collection_id", UUID.class),
                row.getObject("started_by", UUID.class),
                VoteAbout.valueOf(row.getString("about")),
                row.getObject("section_id", UUID.class),
                row.getString("question"),
                VoteWay.valueOf(row.getString("way")),
                row.getInt("max_choices"),
                toInstant(row.getTimestamp("ends_at")),
                toInstant(row.getTimestamp("ended_at")),
                row.getBoolean("shows_names"),
                ResultTime.valueOf(row.getString("shows_result")),
                row.getBoolean("visitors_see_result"),
                row.getBoolean("only_people"),
                row.getBoolean("people_add_answers"),
                row.getObject("chosen_id", UUID.class),
                numbers == null ? null : json.readValue(numbers, NUMBERS),
                row.getObject("voters", Integer.class),
                toInstant(row.getTimestamp("reminded_at")));
    }

    private Ballot toBallot(ResultSet row, int number) throws SQLException {
        return new Ballot(
                row.getObject("vote_id", UUID.class),
                row.getObject("account_id", UUID.class),
                row.getObject("link_id", UUID.class),
                json.readValue(row.getString("choices"), CHOICES));
    }

    private static Instant toInstant(Timestamp time) {
        return time == null ? null : time.toInstant();
    }

    private static OffsetDateTime toTimestamp(Instant time) {
        return time == null ? null : time.atOffset(ZoneOffset.UTC);
    }
}
