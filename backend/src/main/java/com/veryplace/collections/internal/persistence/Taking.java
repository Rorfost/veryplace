package com.veryplace.collections.internal.persistence;

/** If people can take things of a collection, and who may know about it. */
public enum Taking {
    /** Only the owner and editors give work, and take something themselves. */
    OFF,
    /** Everybody who can open the collection and has a login. All of them see who took what. */
    OPEN,
    /** A wish list. The owner never sees that something is taken. */
    SECRET,
    /** A wish list where the owner sees that something is taken, but not by whom. */
    SECRET_COUNT;

    public boolean isSecret() {
        return this == SECRET || this == SECRET_COUNT;
    }
}
