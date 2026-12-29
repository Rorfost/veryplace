package com.veryplace.collections.internal.service;

import com.veryplace.collections.internal.persistence.CollectionEntity;
import java.util.List;

/** @param things in the order of the user */
public record CollectionDetails(CollectionEntity collection, List<PlacedThing> things) {}
