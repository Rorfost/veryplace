/**
 * Private bookmarks: websites that a user wants to find again. Only the owner can read them. Other people see one only in a
 * collection that its owner shares, and then the module {@code collections} shows it.
 *
 * <p>Other modules get only numbers, from {@link com.veryplace.bookmarks.BookmarkStatistics}. The dashboard of the owner is
 * the only exception, with {@code bookmarks.dashboard}.
 */
@ApplicationModule(
        allowedDependencies = {
            "access",
            "account",
            "collections",
            "common",
            "export",
            "search",
            "sharing",
            "tags",
            "trash"
        })
package com.veryplace.bookmarks;

import org.springframework.modulith.ApplicationModule;
