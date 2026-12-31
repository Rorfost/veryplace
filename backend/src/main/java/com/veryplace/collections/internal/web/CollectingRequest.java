package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.persistence.CollectingRules;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * @param needsLogin true lets only people with an account add something
 * @param showsThings people who add something see the names of everything in the collection
 * @param maxThings for each person
 * @param expiresAt when the link stops. {@code null} for no end
 */
record CollectingRequest(
        @NotNull Boolean needsLogin,
        @NotNull Boolean showsThings,
        @NotNull @Min(1) @Max(CollectingRules.MOST_THINGS) Integer maxThings,
        Instant expiresAt) {

    CollectingRules toRules() {
        return new CollectingRules(needsLogin, showsThings, maxThings);
    }
}
