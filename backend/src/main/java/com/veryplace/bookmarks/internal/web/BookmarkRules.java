package com.veryplace.bookmarks.internal.web;

/** The rules for a bookmark. The database has the same limits for the title and the description. */
final class BookmarkRules {

    static final int MAX_TITLE = 200;
    static final String TITLE_MESSAGE = "must have at most 200 characters";

    static final int MAX_DESCRIPTION = 1000;
    static final String DESCRIPTION_MESSAGE = "must have at most 1,000 characters";

    private BookmarkRules() {}
}
