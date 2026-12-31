package com.veryplace.search;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * What an item needs, so the search finds it.
 *
 * @param ownerIds whose items. It is only the user, or everybody who shares the {@code itemIds} with the user
 * @param words {@code null} finds everything, the newest first
 * @param savedAfter only items that are newer than this. {@code null} for all of them
 * @param itemIds only these items. {@code null} for all of them
 */
public record SearchFilter(Set<UUID> ownerIds, SearchWords words, Instant savedAfter, Set<UUID> itemIds) {

    /** The same words in items of other people. */
    public SearchFilter inItemsOf(Set<UUID> otherIds, Set<UUID> theirItemIds) {
        return new SearchFilter(otherIds, words, savedAfter, theirItemIds);
    }
}
