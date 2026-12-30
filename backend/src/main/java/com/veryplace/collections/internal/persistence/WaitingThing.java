package com.veryplace.collections.internal.persistence;

import com.veryplace.collections.ThingKind;
import java.time.Instant;
import java.util.UUID;

/**
 * Something that a person sent for a collection of somebody else.
 *
 * @param title empty for a file, because the file has its name
 * @param personId empty for somebody without an account. See
 *     {@link com.veryplace.account.AccountDataRemover#SOMEBODY_WHO_LEFT}
 * @param personName only for somebody without an account
 * @param keptAt empty as long as it waits. After that, it has no words any more
 */
public record WaitingThing(
        UUID id,
        ThingKind kind,
        String title,
        String text,
        String url,
        UUID fileId,
        UUID personId,
        String personName,
        Instant addedAt,
        Instant keptAt) {

    public boolean isKept() {
        return keptAt != null;
    }

    /** Leaves out all words, because this could appear in the logs. */
    @Override
    public String toString() {
        return "WaitingThing[id=%s]".formatted(id);
    }
}
