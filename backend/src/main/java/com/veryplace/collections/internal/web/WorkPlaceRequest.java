package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.persistence.WorkPlace;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.UUID;

/** @param untilDay not for a task, because it has its own date */
record WorkPlaceRequest(@NotNull @Min(1) @Max(50) Integer places, LocalDate untilDay) {

    WorkPlace toPlace(UUID placeId) {
        return new WorkPlace(placeId, places, untilDay);
    }
}
