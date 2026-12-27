package com.veryplace.notes.internal.web;

import com.veryplace.notes.internal.service.NoteChanges;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Where the note is, and not its text. A field that the request does not have stays the same.
 *
 * @param pinned true keeps the note at the top of the list
 * @param folderId {@code null} takes the note out of its folder
 * @param tagIds all tags that the note has from now on
 */
record UpdateNoteRequest(
        Boolean pinned,
        @Schema(nullable = true) Optional<UUID> folderId,

        @Size(max = NoteRules.MAX_TAGS, message = NoteRules.TAGS_MESSAGE)
        List<@NotNull UUID> tagIds) {

    NoteChanges toChanges() {
        return new NoteChanges(pinned, folderId, tagIds);
    }
}
