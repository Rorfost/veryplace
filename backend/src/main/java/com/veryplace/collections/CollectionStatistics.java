package com.veryplace.collections;

/** The number of collections, for the module {@code admin}. Never a name, because collections are private. */
public interface CollectionStatistics {

    /** The collections of all users, without the trash. */
    long count();
}
