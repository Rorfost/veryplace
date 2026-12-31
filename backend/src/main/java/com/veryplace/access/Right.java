package com.veryplace.access;

/** What somebody may do with a thing, from low to high. Each one includes the ones before it. */
public enum Right {
    VIEW,

    /** Put new things into a collection, and change or take out only these. */
    ADD,

    EDIT,

    /** Also to delete it, to share it and to give access. Nobody can give this right to somebody else. */
    OWNER;

    public boolean includes(Right other) {
        return compareTo(other) >= 0;
    }

    /** @throws RightTooLowException when this right does not include the other one */
    public void mustInclude(Right needed) {
        if (!includes(needed)) {
            throw new RightTooLowException();
        }
    }

    Right atMost(Right highest) {
        return includes(highest) ? highest : this;
    }
}
