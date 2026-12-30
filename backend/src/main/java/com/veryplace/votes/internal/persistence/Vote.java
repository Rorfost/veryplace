package com.veryplace.votes.internal.persistence;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * One vote with its rules.
 *
 * @param accountId the owner of the collection
 * @param startedBy the editor who started it. Empty for the owner
 * @param sectionId only for the things of one section
 * @param maxChoices only for {@link VoteWay#CHOOSE}
 * @param endedAt empty as long as the vote is open. See {@link #isEnded}
 * @param chosenId what the owner decided: an answer, or a place in the collection
 * @param numbers only after the end of a vote without names: how often each answer was chosen
 * @param voters how many people voted. Only together with the numbers
 */
public record Vote(
        UUID id,
        UUID accountId,
        UUID collectionId,
        UUID startedBy,
        VoteAbout about,
        UUID sectionId,
        String question,
        VoteWay way,
        int maxChoices,
        Instant endsAt,
        Instant endedAt,
        boolean showsNames,
        ResultTime showsResult,
        boolean visitorsSeeResult,
        boolean onlyPeople,
        boolean peopleAddAnswers,
        UUID chosenId,
        Map<UUID, Map<Choice, Integer>> numbers,
        Integer voters,
        Instant remindedAt) {

    /** The job that ends votes can come some minutes later. */
    public boolean isEnded() {
        return endedAt != null || (endsAt != null && !Instant.now().isBefore(endsAt));
    }

    /** What people said is gone, so nobody can go on. */
    public boolean isFinal() {
        return isEnded() && !showsNames;
    }

    /** Leaves out the question, because this could appear in the logs. */
    @Override
    public String toString() {
        return "Vote[id=%s]".formatted(id);
    }
}
