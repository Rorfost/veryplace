package com.veryplace.search;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * What an item needs, so the search finds it.
 *
 * @param accountId the owner
 * @param words {@code null} finds everything, the newest first
 * @param savedAfter only items that are newer than this. {@code null} for all of them
 * @param itemIds only these items. {@code null} for all of them
 */
public record SearchFilter(UUID accountId, SearchWords words, Instant savedAfter, Set<UUID> itemIds) {}
