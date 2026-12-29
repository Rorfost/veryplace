package com.veryplace.collections;

/** What a collection can hold. A new kind also needs a {@link Things}. A secret cannot be here, because it opens only once. */
public enum ThingKind {
    NOTE,
    FILE,
    BOOKMARK,
    TASK,
    LINK,
    TEXT
}
