package com.veryplace.access;

import java.util.UUID;

/** A thing with exactly one owner, such as a note. */
public interface OwnedThing {

    AccessKind accessKind();

    UUID getId();

    /** The owner. */
    UUID getAccountId();
}
