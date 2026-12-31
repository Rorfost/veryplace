package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.service.PlaceService;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/**
 * @param placeIds the places of the things in the collection. Places that are not there are only left out
 * @param isTicked false takes the ticks away
 */
record TickRequest(
        @NotEmpty @Size(max = PlaceService.MAX_THINGS, message = "must have at most 500 places")
        List<@NotNull UUID> placeIds,

        @NotNull Boolean isTicked) {}
