package com.veryplace.search.internal.service;

import com.veryplace.search.FoundItem;
import com.veryplace.search.SearchPosition;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * @param collections the best collections, only on the first page of a search in everything. They are not in the items
 * @param shared things of other people, only on the first page
 * @param next {@code null} on the last page
 */
public record SearchPage(List<FoundItem> collections, List<FoundItem> items, Shared shared, SearchPosition next) {

    public static final Shared NOTHING_SHARED = new Shared(List.of(), Map.of());

    /** @param owners the names of the people who share the items. The keys are their accounts */
    public record Shared(List<FoundItem> items, Map<UUID, String> owners) {}
}
