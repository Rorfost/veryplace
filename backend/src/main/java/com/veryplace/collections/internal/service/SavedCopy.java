package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessKind;
import java.util.List;
import java.util.UUID;

/**
 * What a person has after "Save to my VeryPlace".
 *
 * @param kind what the copy is. A short link becomes a bookmark, and a shared text becomes a note
 * @param leftOut the things of a collection that have no copy
 */
public record SavedCopy(AccessKind kind, UUID id, List<LeftOut> leftOut) {

    /** @param name {@code null} when even the name is behind a password */
    public record LeftOut(String name, Reason reason) {}

    public enum Reason {
        /** A file that needs more space than the person has. */
        NO_SPACE,
        /** A short link or a text with a password or a limit. */
        PROTECTED,
        /** The owner does not want copies of this thing. */
        COPIES_OFF
    }
}
