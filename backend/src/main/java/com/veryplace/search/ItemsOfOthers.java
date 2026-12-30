package com.veryplace.search;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What other people share with a user.
 *
 * @param owners the names of these people. The keys are their accounts
 * @param itemIds what the user can open now
 */
public record ItemsOfOthers(Map<UUID, String> owners, Map<SearchKind, Set<UUID>> itemIds) {}
