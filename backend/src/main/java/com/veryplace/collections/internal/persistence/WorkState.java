package com.veryplace.collections.internal.persistence;

public enum WorkState {
    TAKEN,
    /** The person finished it, and the owner did not look at it yet. */
    WAITING,
    DONE
}
