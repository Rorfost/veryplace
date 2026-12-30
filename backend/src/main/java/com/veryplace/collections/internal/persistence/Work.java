package com.veryplace.collections.internal.persistence;

import java.time.Instant;
import java.util.UUID;

/**
 * One person has one thing of a collection.
 *
 * @param linkId the link that this person used. Empty for the owner and the people in the list
 * @param givenBy empty when the person took it
 * @param note one sentence from the person who gave it
 * @param answer what is missing, from the person who checked it
 */
public record Work(
        UUID id,
        UUID collectionId,
        UUID placeId,
        UUID accountId,
        UUID linkId,
        UUID givenBy,
        String note,
        WorkState state,
        String answer,
        Instant remindAt,
        Instant takenAt,
        Instant doneAt) {

    /** Leaves out the words and the person, because this could appear in the logs. */
    @Override
    public String toString() {
        return "Work[id=%s]".formatted(id);
    }
}
