package com.veryplace.notes.internal.web;

import com.veryplace.notes.internal.persistence.NotePreview;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * One note in the list.
 *
 * @param title empty when the note has no title
 * @param preview at most the first 200 characters, without a format
 * @param found only for a search: the text around the first found word. Empty when only the title has the words
 * @param folderId empty when the note is in no folder
 * @param isShared true when other people can open the note now
 * @param changedAt the last new title or text
 */
record NotePreviewResponse(
        UUID id,
        @Schema(nullable = true) String title,
        String preview,
        @Schema(nullable = true) String found,
        @Schema(nullable = true) UUID folderId,
        List<UUID> tagIds,
        boolean pinned,
        boolean isShared,
        Instant createdAt,
        Instant changedAt) {

    static NotePreviewResponse from(NotePreview note, boolean isShared) {
        return new NotePreviewResponse(
                note.id(),
                note.title(),
                note.preview(),
                note.found(),
                note.folderId(),
                note.tagIds(),
                note.pinned(),
                isShared,
                note.createdAt(),
                note.changedAt());
    }
}
