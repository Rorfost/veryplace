package com.veryplace.votes.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.collections.TestCollections;
import com.veryplace.ownership.SharedPrivateItem;
import com.veryplace.ownership.SharedPrivateItem.Shared;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** A question in a collection, which its owner started. */
@TestComponent
public class VoteItem implements SharedPrivateItem {

    private static final String RULES = """
            {"question": "Which day?", "showsNames": true, "showsResult": "ALWAYS",
                "visitorsSeeResult": false, "onlyPeople": false, "peopleAddAnswers": true}
            """;

    public static final String NEW_VOTE = """
            {"about": "ANSWERS", "way": "CHOOSE", "rules": %s, "answers": [{"text": "Friday"}]}
            """.formatted(RULES);

    private final JdbcClient jdbc;

    VoteItem(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/votes/{voteId}";
    }

    @Override
    public String create(UUID ownerId) {
        return "/api/v1/votes/" + insert(jdbc, ownerId);
    }

    static UUID insert(JdbcClient jdbc, UUID ownerId) {
        return jdbc.sql("""
                        INSERT INTO votes
                            (account_id, collection_id, about, question, way, shows_names, shows_result, people_add_answers)
                        VALUES (?, ?, 'ANSWERS', 'Which day?', 'CHOOSE', TRUE, 'ALWAYS', TRUE) RETURNING id
                        """)
                .params(ownerId, TestCollections.insert(jdbc, ownerId))
                .query(UUID.class)
                .single();
    }

    @Override
    public String createFor(String address, UUID ownerId) {
        String created = create(ownerId);

        if (address.endsWith("/reopen")) {
            change(created, "ended_at");
        }

        if (address.endsWith("/restore")) {
            change(created, "deleted_at");
        }

        return created;
    }

    private void change(String address, String column) {
        jdbc.sql("UPDATE votes SET %s = now() WHERE id = ?".formatted(column))
                .param(SharedPrivateItem.lastIdOf(address))
                .update();
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of(
                "PUT /api/v1/votes/{voteId}", RULES,
                "PUT /api/v1/votes/{voteId}/my-vote", "{\"choices\": []}",
                "PUT /api/v1/votes/{voteId}/chosen", "{\"answerId\": null}",
                "POST /api/v1/votes/{voteId}/answers", "{\"text\": \"Sunday\"}");
    }

    @Override
    public Optional<String> findSaved(String address) {
        return Optional.of(jdbc.sql("""
                        SELECT CAST(v AS TEXT) || (SELECT count(*) FROM vote_answers WHERE vote_id = v.id)
                        FROM votes v WHERE id = ?
                        """)
                .param(SharedPrivateItem.lastIdOf(address))
                .query(String.class)
                .single());
    }

    @Override
    public Map<String, Right> rights() {
        return Map.of(
                "GET /api/v1/votes/{voteId}", Right.VIEW,
                "PUT /api/v1/votes/{voteId}/my-vote", Right.VIEW,
                "POST /api/v1/votes/{voteId}/answers", Right.VIEW);
    }

    @Override
    public Shared sharedFor(String address, UUID ownerId) {
        return new Shared(AccessKind.COLLECTION, findCollection(jdbc, SharedPrivateItem.lastIdOf(address)));
    }

    static UUID findCollection(JdbcClient jdbc, UUID voteId) {
        return jdbc.sql("SELECT collection_id FROM votes WHERE id = ?")
                .param(voteId)
                .query(UUID.class)
                .single();
    }
}
