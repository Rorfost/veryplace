package com.veryplace.collections.internal.persistence;

import java.time.Instant;
import java.util.UUID;

/**
 * Somebody who gets an email when something is new in a collection.
 *
 * @param linkId the link that this person used. Empty for somebody in the list of people
 * @param toldUntil the person knows everything until this moment
 * @param stopKey whoever has it can stop the emails, and nothing else
 */
public record Follower(
        UUID id,
        UUID collectionId,
        UUID accountId,
        UUID linkId,
        Instant followedAt,
        Instant toldUntil,
        String stopKey) {

    /** Leaves out the key, because this could appear in the logs. */
    @Override
    public String toString() {
        return "Follower[id=%s]".formatted(id);
    }
}
