package com.veryplace.search;

import java.util.List;
import java.util.UUID;

/** Finds the items of one kind. It never finds an item in the trash, or an item of somebody else. */
public interface Search {

    SearchKind kind();

    /**
     * The items of one user that have all words, in the order of {@link FoundItem#BEST_FIRST}.
     *
     * @param after the last item of the page before. {@code null} for the first page
     */
    List<FoundItem> find(UUID accountId, SearchWords words, SearchPosition after, int max);
}
