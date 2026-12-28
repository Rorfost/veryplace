package com.veryplace.trash;

import java.time.Duration;
import java.time.Instant;

/** How long a deleted item stays in the trash. It is the same for every kind. */
public final class TrashTime {

    private static final Duration LENGTH = Duration.ofDays(30);

    private TrashTime() {}

    /** An item that was deleted before this is gone for its owner, and a job deletes it for good. */
    public static Instant oldestDeletion() {
        return Instant.now().minus(LENGTH);
    }

    public static Instant endFor(Instant deletedAt) {
        return deletedAt.plus(LENGTH);
    }
}
