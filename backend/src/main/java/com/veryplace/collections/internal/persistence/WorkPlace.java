package com.veryplace.collections.internal.persistence;

import java.time.LocalDate;
import java.util.UUID;

/**
 * @param places how many people can take the thing
 * @param untilDay empty without a last day, and for a task, because it has its own
 */
public record WorkPlace(UUID placeId, int places, LocalDate untilDay) {

    public static WorkPlace simple(UUID placeId) {
        return new WorkPlace(placeId, 1, null);
    }
}
