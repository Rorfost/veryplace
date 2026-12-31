package com.veryplace.search;

import java.time.Instant;
import java.util.Comparator;
import java.util.UUID;

/**
 * One result of the search.
 *
 * @param ownerId the user, or somebody who shares the item with the user
 * @param name what the owner knows the item by. Empty only when there is nothing to show
 * @param found a part of the text around the first found word. Empty when only the name has it
 * @param url the website of a bookmark. Empty for all other kinds
 * @param savedAt the last change of a note. For all other kinds, the time when the user added the item
 * @param inName true when the name has all words
 */
public record FoundItem(
        SearchKind kind,
        UUID id,
        UUID ownerId,
        String name,
        String found,
        String url,
        Instant savedAt,
        boolean inName) {

    /**
     * First the items with all words in their name, then the newest. Compares the IDs as text, because PostgreSQL sorts
     * them like this and Java does not.
     */
    public static final Comparator<FoundItem> BEST_FIRST = Comparator.comparing(FoundItem::inName)
            .thenComparing(FoundItem::savedAt)
            .thenComparing(item -> item.id().toString())
            .reversed();

    public SearchPosition position() {
        return new SearchPosition(inName, savedAt, id);
    }
}
