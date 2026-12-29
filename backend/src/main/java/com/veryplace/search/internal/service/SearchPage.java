package com.veryplace.search.internal.service;

import com.veryplace.search.FoundItem;
import com.veryplace.search.SearchPosition;
import java.util.List;

/**
 * @param collections the best collections, only on the first page of a search in everything. They are not in the items
 * @param next {@code null} on the last page
 */
public record SearchPage(List<FoundItem> collections, List<FoundItem> items, SearchPosition next) {}
