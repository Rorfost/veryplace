package com.veryplace.notes.internal.web;

import com.veryplace.notes.internal.service.NoteChanges;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/**
 * How the owner finds the note, and not its text. A field that the request does not have stays the same.
 *
 * @param pinned true keeps the note at the top of the list
 * @param tagIds all tags that the note has from now on
 */
record UpdateNoteRequest(
        Boolean pinned,

        @Size(max = NoteRules.MAX_TAGS, message = NoteRules.TAGS_MESSAGE)
        List<@NotNull UUID> tagIds) {

    NoteChanges toChanges() {
        return new NoteChanges(pinned, tagIds);
    }
}
