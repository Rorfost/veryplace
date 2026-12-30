package com.veryplace.votes.internal.persistence;

import java.util.Map;
import java.util.UUID;

/**
 * What one person said. Nobody but this person may see it when the vote is without names.
 *
 * @param linkId the link that this person used. Empty for the owner and the people in the list
 * @param choices the keys are answers, or places in the collection
 */
public record Ballot(UUID voteId, UUID accountId, UUID linkId, Map<UUID, Choice> choices) {

    /** Leaves out everything, because this could appear in the logs. */
    @Override
    public String toString() {
        return "Ballot[hidden]";
    }
}
