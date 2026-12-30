package com.veryplace.votes.internal.service;

import com.veryplace.common.BackgroundJob;
import com.veryplace.common.DueWork;
import com.veryplace.trash.TableTrash;
import com.veryplace.trash.TrashKind;
import com.veryplace.trash.TrashTime;
import com.veryplace.votes.internal.persistence.VoteRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

/** The deleted votes. What people said is deleted together with them. */
@Service
class VoteTrash extends TableTrash {

    private static final String OLD_VOTES = "delete-old-votes";
    private static final int AT_ONCE = 1000;

    private final VoteRepository votes;
    private final DueWork dueWork;

    VoteTrash(
            JdbcClient jdbc,
            ApplicationEventPublisher events,
            TransactionOperations transactions,
            VoteRepository votes,
            DueWork dueWork) {
        super(jdbc, events, transactions, TrashKind.VOTE, "votes", "question");
        this.votes = votes;
        this.dueWork = dueWork;
    }

    @BackgroundJob(OLD_VOTES)
    public void deleteOldVotes() {
        dueWork.run(OLD_VOTES, votes.findOldInTheTrash(TrashTime.oldestDeletion(), AT_ONCE), this::deleteAfterItsTime);
    }
}
