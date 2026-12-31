package com.veryplace.votes.internal.persistence;

import java.time.Instant;

/**
 * What the owner or an editor decides about a vote.
 *
 * @param endsAt {@code null} for no end
 */
public record VoteRules(
        String question,
        Instant endsAt,
        boolean showsNames,
        ResultTime showsResult,
        boolean visitorsSeeResult,
        boolean onlyPeople,
        boolean peopleAddAnswers) {

    /** Leaves out the question, because this could appear in the logs. */
    @Override
    public String toString() {
        return "VoteRules[hidden]";
    }
}
