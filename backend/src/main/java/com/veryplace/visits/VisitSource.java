package com.veryplace.visits;

/** Where a visitor was before. The browser tells us only one of these words, and never the address. */
public enum VisitSource {
    /** Typed the address, used a bookmark or came from an app that does not say its name. */
    DIRECT,
    SEARCH,
    SOCIAL,
    OTHER_WEBSITE
}
