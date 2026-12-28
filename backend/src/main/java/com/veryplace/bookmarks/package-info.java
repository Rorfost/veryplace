/**
 * Private bookmarks: websites that a user wants to find again. Only the owner can read them, and nothing here is ever
 * shared.
 *
 * <p>Other modules get only numbers, from {@link com.veryplace.bookmarks.BookmarkStatistics}.
 */
@ApplicationModule(allowedDependencies = {"common", "search", "tags", "trash"})
package com.veryplace.bookmarks;

import org.springframework.modulith.ApplicationModule;
