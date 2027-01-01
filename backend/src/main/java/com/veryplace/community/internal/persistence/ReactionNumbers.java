package com.veryplace.community.internal.persistence;

import java.util.UUID;

/**
 * What people think of one collection.
 *
 * @param saves how many people saved an own copy
 */
public record ReactionNumbers(UUID collectionId, int thanks, int saves) {}
