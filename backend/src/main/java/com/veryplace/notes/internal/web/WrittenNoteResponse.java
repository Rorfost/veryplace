package com.veryplace.notes.internal.web;

import com.veryplace.notes.internal.persistence.NoteEntity;
import java.time.Instant;

/**
 * Only what the browser does not know yet. The text stays out, because it can be long and the browser saves often.
 *
 * @param version send it back with the next text
 */
record WrittenNoteResponse(int version, Instant changedAt) {

    static WrittenNoteResponse from(NoteEntity note) {
        return new WrittenNoteResponse(note.getVersion(), note.getChangedAt());
    }
}
