package com.veryplace.collections.internal.service;

import com.veryplace.collections.Thing;
import com.veryplace.collections.internal.persistence.Place;

/** @param place the place in the collection. The same thing has another one in every collection */
public record PlacedThing(Place place, Thing thing) {}
