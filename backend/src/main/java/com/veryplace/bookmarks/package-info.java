/**
 * Private bookmarks: websites that a user wants to find again. Only the owner can read them, and nothing here is ever
 * shared.
 *
 * <p>Other modules get only numbers, from {@link com.veryplace.bookmarks.BookmarkStatistics}. The dashboard of the owner is
 * the only exception, with {@code bookmarks.dashboard}.
 */
@ApplicationModule(allowedDependencies = {"account", "collections", "common", "export", "search", "tags", "trash"})
package com.veryplace.bookmarks;

import org.springframework.modulith.ApplicationModule;
