package com.veryplace.collections.internal.service;

import com.veryplace.collections.internal.persistence.CollectingRules;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import java.util.List;

/**
 * What somebody sees who opened a link that only collects.
 *
 * @param owner {@code null} when the owner wants to stay unknown
 * @param left how many more things this person can add
 * @param things what is in the collection. Empty as long as the owner does not show it
 * @param own what this person sent before, the newest first
 */
public record CollectingPage(
        CollectionEntity collection,
        SharedCollection.Owner owner,
        CollectingRules rules,
        int left,
        List<PlacedThing> things,
        WaitingThings own) {}
