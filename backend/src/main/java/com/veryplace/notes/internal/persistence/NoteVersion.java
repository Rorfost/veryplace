package com.veryplace.notes.internal.persistence;

import java.time.Instant;
import java.util.UUID;

/**
 * An older title and text of a note.
 *
 * @param title empty when the note had no title
 * @param text without a format. In a list, only its start
 * @param writtenBy empty for the owner. See {@link com.veryplace.account.AccountDataRemover#SOMEBODY_WHO_LEFT}
 */
public record NoteVersion(UUID id, String title, String text, UUID writtenBy, Instant writtenAt) {

    /** Leaves out the title and the text, because this could appear in the logs. */
    @Override
    public String toString() {
        return "NoteVersion[%s]".formatted(id);
    }
}
