package com.veryplace.votes.internal.service;

import com.veryplace.account.Person;
import com.veryplace.votes.internal.persistence.Choice;
import com.veryplace.votes.internal.persistence.Vote;
import com.veryplace.votes.internal.persistence.VoteAnswer;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A vote for one person. It has only what this person may see.
 *
 * @param answers what people can choose. For the things of a collection, the text is the name of the thing
 * @param startedByMe the user who is logged in started it
 * @param canManage this person can change, end and decide it
 * @param cannotVote why this person cannot vote. {@code null} when it is possible
 * @param voters how many people voted
 * @param result {@code null} when this person may not see it now
 * @param hidden why there is no result. {@code null} when there is one
 * @param mine what this person said. Empty without a vote
 * @param missing who did not vote yet. {@code null} for everybody who may not know it
 * @param canRemind this person can remind the missing ones
 */
public record VoteView(
        Vote vote,
        List<VoteAnswer> answers,
        boolean startedByMe,
        boolean canManage,
        CannotVote cannotVote,
        int voters,
        List<AnswerResult> result,
        HiddenResult hidden,
        Map<UUID, Choice> mine,
        List<Person> missing,
        boolean canRemind) {

    public enum CannotVote {
        LOG_IN,
        ENDED,
        ONLY_PEOPLE
    }

    public enum HiddenResult {
        LOG_IN,
        VOTE_FIRST,
        AT_END,
        /** Without names, two votes would say who chose what. */
        TOO_FEW
    }

    /** @param people only with names */
    public record AnswerResult(UUID answerId, Map<Choice, Integer> numbers, List<Voter> people) {}

    /** @param person empty for the user who is logged in, and for somebody who left */
    public record Voter(boolean isMe, Person person, Choice choice) {}
}
