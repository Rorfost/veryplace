package com.veryplace.notes;

import java.time.Instant;
import java.util.UUID;

/** The numbers of the notes, for the module {@code admin}. Never a title or a text, because notes are private. */
public interface NoteStatistics {

    /** The notes of all users, without the trash. */
    long count();

    UserNoteNumbers countOf(UUID accountId);

    /** The notes from this time that still exist, without the trash. */
    long countNew(Instant from, Instant to);
}
