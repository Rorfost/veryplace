package com.veryplace.collections;

import java.time.Instant;

/** The number of collections, for the module {@code admin}. Never a name, because collections are private. */
public interface CollectionStatistics {

    /** The collections of all users, without the trash. */
    long count();

    /** The collections from this time that still exist, without the trash. */
    long countNew(Instant from, Instant to);
}
