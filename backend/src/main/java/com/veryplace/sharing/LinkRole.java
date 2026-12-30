package com.veryplace.sharing;

/** What a link to a thing is for. The database has the same list. */
public enum LinkRole {
    /** The one in the share box. Everything that has only one link has this one. */
    MAIN,
    /** One more link to the same thing, such as one for another group of people. */
    EXTRA,
    /** People who open it add things to a collection. It shows nothing that is in the collection. */
    COLLECT
}
