package com.veryplace.bookmarks.internal.persistence;

import java.util.UUID;

/**
 * Which bookmarks the user wants to see.
 *
 * @param collectionId only the ones in this collection. {@code null} for all
 * @param tagId only the ones with this tag. {@code null} for all
 */
public record BookmarkFilter(UUID collectionId, UUID tagId) {}
