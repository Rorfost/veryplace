package com.veryplace.bookmarks.internal.persistence;

import java.util.UUID;

/**
 * Which bookmarks the user wants to see.
 *
 * @param folderId only the ones in this folder. {@code null} for all
 * @param tagId only the ones with this tag. {@code null} for all
 */
public record BookmarkFilter(UUID folderId, UUID tagId) {}
