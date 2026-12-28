package com.veryplace.trash;

import java.time.Instant;
import java.util.UUID;

/**
 * A place in the list. It holds the values of an item and not only its ID, because the owner may restore exactly this
 * item before the next page loads.
 */
public record TrashPosition(Instant deletedAt, UUID id) {

    private static final String SEPARATOR = "_";

    /** Reads {@link #toString}. Spring also calls it for a parameter of a request. */
    public static TrashPosition valueOf(String text) {
        String[] parts = text.split(SEPARATOR, 2);

        if (parts.length < 2) {
            throw new IllegalArgumentException("Not a place in the trash");
        }

        return new TrashPosition(Instant.parse(parts[0]), UUID.fromString(parts[1]));
    }

    @Override
    public String toString() {
        return deletedAt + SEPARATOR + id;
    }
}
