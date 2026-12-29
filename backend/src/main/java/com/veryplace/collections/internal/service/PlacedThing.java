package com.veryplace.collections.internal.service;

import com.veryplace.collections.Thing;
import java.util.UUID;

/** @param placeId the place in the collection. The same thing has another one in every collection */
public record PlacedThing(UUID placeId, Thing thing) {}
