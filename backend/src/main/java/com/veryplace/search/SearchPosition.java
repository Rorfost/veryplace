package com.veryplace.search;

import com.fasterxml.jackson.annotation.JsonCreator;
import java.time.Instant;
import java.util.UUID;

/**
 * A place in the results. It holds the values of an item and not only its ID, because the owner may change or delete
 * exactly this item before the next page loads.
 */
public record SearchPosition(boolean inName, Instant savedAt, UUID id) {

    private static final String SEPARATOR = "_";

    /** Reads {@link #toString}. */
    @JsonCreator
    public static SearchPosition valueOf(String text) {
        String[] parts = text.split(SEPARATOR, 3);

        if (parts.length < 3) {
            throw new IllegalArgumentException("Not a place in the results");
        }

        return new SearchPosition(Boolean.parseBoolean(parts[0]), Instant.parse(parts[1]), UUID.fromString(parts[2]));
    }

    @Override
    public String toString() {
        return inName + SEPARATOR + savedAt + SEPARATOR + id;
    }
}
