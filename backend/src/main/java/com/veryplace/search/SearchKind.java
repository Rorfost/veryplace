package com.veryplace.search;

/** What the search can find. A new kind also needs a {@link Search}. */
public enum SearchKind {
    COLLECTION,
    NOTE,
    TASK,
    BOOKMARK,
    FILE,
    LINK,
    TEXT,
    SECRET
}
