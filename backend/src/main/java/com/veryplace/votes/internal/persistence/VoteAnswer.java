package com.veryplace.votes.internal.persistence;

import java.time.LocalDate;
import java.util.UUID;

/**
 * @param day only for an answer that is a day. Then the text has the same day in words
 * @param addedBy empty for the one who started the vote
 */
public record VoteAnswer(UUID id, UUID voteId, String text, LocalDate day, UUID addedBy) {

    /** Leaves out the text, because this could appear in the logs. */
    @Override
    public String toString() {
        return "VoteAnswer[id=%s]".formatted(id);
    }
}
