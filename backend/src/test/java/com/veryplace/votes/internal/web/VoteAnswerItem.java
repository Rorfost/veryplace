package com.veryplace.votes.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.ownership.SharedPrivateItem;
import com.veryplace.ownership.SharedPrivateItem.Shared;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** An answer to a question. */
@TestComponent
public class VoteAnswerItem implements SharedPrivateItem {

    private final JdbcClient jdbc;

    VoteAnswerItem(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/votes/{voteId}/answers/{answerId}";
    }

    @Override
    public String create(UUID ownerId) {
        UUID voteId = VoteItem.insert(jdbc, ownerId);
        UUID answerId = jdbc.sql("INSERT INTO vote_answers (vote_id, text) VALUES (?, 'Friday') RETURNING id")
                .param(voteId)
                .query(UUID.class)
                .single();

        return "/api/v1/votes/%s/answers/%s".formatted(voteId, answerId);
    }

    @Override
    public Optional<String> findSaved(String address) {
        return Optional.of(jdbc.sql("SELECT text FROM vote_answers WHERE id = ?")
                .param(SharedPrivateItem.lastIdOf(address))
                .query(String.class)
                .optional()
                .orElse("deleted"));
    }

    @Override
    public Map<String, Right> rights() {
        return Map.of();
    }

    @Override
    public Shared sharedFor(String address, UUID ownerId) {
        return new Shared(AccessKind.COLLECTION, VoteItem.findCollection(jdbc, UUID.fromString(address.split("/")[4])));
    }
}
