package com.veryplace.collections.internal.persistence;

import com.veryplace.collections.ThingKind;
import java.time.Instant;
import java.util.UUID;

/**
 * Something that happened in a collection.
 *
 * @param personId who did it. Empty for the owner. See {@link com.veryplace.account.AccountDataRemover#SOMEBODY_WHO_LEFT}
 * @param placeId the place that the thing had. Only when it was taken out
 */
public record HistoryEntry(
        UUID id, UUID personId, Action action, ThingKind kind, UUID thingId, UUID placeId, Instant happenedAt) {

    public enum Action {
        ADDED,
        CHANGED,
        TAKEN_OUT
    }
}
