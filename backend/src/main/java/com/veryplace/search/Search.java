package com.veryplace.search;

import java.util.List;

/** Finds the items of one kind. It never finds an item in the trash, or an item of somebody else. */
public interface Search {

    SearchKind kind();

    /**
     * The items that fit the filter, in the order of {@link FoundItem#BEST_FIRST}.
     *
     * @param after the last item of the page before. {@code null} for the first page
     */
    List<FoundItem> find(SearchFilter filter, SearchPosition after, int max);
}
