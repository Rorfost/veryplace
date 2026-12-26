package com.veryplace.storage;

/**
 * Every module that keeps something in the storage says how much it is. The module {@code files} adds it up, so the
 * whole app stays below the limit of our plan.
 */
public interface StorageUsage {

    long countBytes();
}
