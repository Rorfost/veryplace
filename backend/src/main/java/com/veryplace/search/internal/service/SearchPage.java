package com.veryplace.search.internal.service;

import com.veryplace.search.FoundItem;
import com.veryplace.search.SearchPosition;
import java.util.List;

/** @param next {@code null} on the last page */
public record SearchPage(List<FoundItem> items, SearchPosition next) {}
