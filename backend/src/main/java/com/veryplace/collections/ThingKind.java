package com.veryplace.collections;

import com.veryplace.access.AccessKind;
import java.util.Optional;

/** What a collection can hold. A new kind also needs a {@link Things}. A secret cannot be here, because it opens only once. */
public enum ThingKind {
    NOTE,
    FILE,
    BOOKMARK,
    TASK,
    LINK,
    TEXT;

    /** Empty for a collection, because it cannot be in another one. */
    public static Optional<ThingKind> of(AccessKind kind) {
        return kind == AccessKind.COLLECTION ? Optional.empty() : Optional.of(valueOf(kind.name()));
    }
}
