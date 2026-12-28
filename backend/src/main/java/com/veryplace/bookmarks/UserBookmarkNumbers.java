package com.veryplace.bookmarks;

/**
 * How many bookmarks one user has.
 *
 * @param bookmarks without the trash
 */
public record UserBookmarkNumbers(long bookmarks, long bookmarksInTheTrash) {}
