package com.veryplace.votes.internal.service;

import com.veryplace.account.TableRemover;
import com.veryplace.votes.internal.persistence.VoteRepository;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** The own votes go away. What this person said in the votes of others follows its own rules. */
@Component
class VoteRemover extends TableRemover {

    private final VoteRepository votes;

    VoteRemover(JdbcClient jdbc, VoteRepository votes) {
        super(jdbc, "votes");
        this.votes = votes;
    }

    @Override
    public void removeAll(UUID accountId) {
        super.removeAll(accountId);
        votes.forgetVoter(accountId);
        forgetPerson(accountId, "votes", "started_by");
        forgetPerson(accountId, "vote_answers", "added_by");
    }
}
