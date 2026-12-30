package com.veryplace.votes.internal.persistence;

/** When people see the result. The owner of the collection always sees it. */
public enum ResultTime {
    ALWAYS,
    /** After the own vote. */
    AFTER_VOTE,
    AT_END
}
