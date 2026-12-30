package com.veryplace.access;

/** The things that other people can open. A secret cannot be here, because it opens only once. */
public enum AccessKind {
    COLLECTION(Right.EDIT, true),
    NOTE(Right.EDIT, true),

    /** To change a file, somebody uploads a new one. */
    FILE(Right.VIEW, true),

    TASK(Right.EDIT, false),
    BOOKMARK(Right.EDIT, false),

    // The owner may have sent the same address to other people. So nobody else can change where it goes.
    LINK(Right.VIEW, false),
    TEXT(Right.VIEW, false);

    private final Right highest;
    private final boolean hasPeople;

    AccessKind(Right highest, boolean hasPeople) {
        this.highest = highest;
        this.hasPeople = hasPeople;
    }

    /** The most that somebody else can get, also when the right in the collection is higher. */
    public Right highest() {
        return highest;
    }

    /** False for a thing that other people reach only through a collection. */
    public boolean hasPeople() {
        return hasPeople;
    }
}
