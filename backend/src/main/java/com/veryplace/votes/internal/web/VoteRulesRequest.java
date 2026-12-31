package com.veryplace.votes.internal.web;

import com.veryplace.common.UserInput;
import com.veryplace.votes.internal.persistence.ResultTime;
import com.veryplace.votes.internal.persistence.VoteRules;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * All rules of a vote. They take the place of the ones before.
 *
 * @param endsAt nobody can vote after this time. Without it, the vote is open until somebody ends it
 * @param showsNames false hides who chose what, also from the owner. Nobody can turn it on again
 * @param visitorsSeeResult also visitors without a login see the numbers, but never the names
 * @param onlyPeople only the people in the list can vote, and nobody who has only the link
 */
record VoteRulesRequest(
        @NotBlank @Size(max = 200, message = "must have at most 200 characters")
        String question,

        Instant endsAt,
        @NotNull Boolean showsNames,
        @NotNull ResultTime showsResult,
        @NotNull Boolean visitorsSeeResult,
        @NotNull Boolean onlyPeople,
        @NotNull Boolean peopleAddAnswers) {

    VoteRulesRequest {
        question = UserInput.onOneLine(question);
    }

    VoteRules toRules() {
        return new VoteRules(
                question, endsAt, showsNames, showsResult, visitorsSeeResult, onlyPeople, peopleAddAnswers);
    }

    /** Leaves out the question, because this could appear in the logs. */
    @Override
    public String toString() {
        return "VoteRulesRequest[hidden]";
    }
}
