package com.veryplace.collections.internal.service;

import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import java.util.Map;

/** @param things how many things of each kind are in it, without the trash. A kind without a thing is missing */
public record CollectionSummary(CollectionEntity collection, Map<ThingKind, Long> things) {}
