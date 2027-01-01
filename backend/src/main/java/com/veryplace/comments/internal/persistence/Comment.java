package com.veryplace.comments.internal.persistence;

import java.time.Instant;
import java.util.UUID;

/** @param accountId who wrote it */
public record Comment(UUID id, UUID collectionId, UUID accountId, String text, Instant writtenAt) {

    /** Leaves out the text, because this could appear in the logs. */
    @Override
    public String toString() {
        return "Comment[" + id + "]";
    }
}
