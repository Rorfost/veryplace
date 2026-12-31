package com.veryplace.notes.internal.web;

import com.veryplace.notes.internal.service.NotePage;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** @param nextCursor send it back to get the next page. Empty on the last page */
record NotesResponse(
        List<NotePreviewResponse> items,
        @Schema(nullable = true) UUID nextCursor) {

    /** @param shared the notes of this page that other people can open now */
    static NotesResponse from(NotePage page, Set<UUID> shared) {
        return new NotesResponse(
                page.notes().stream()
                        .map(note -> NotePreviewResponse.from(note, shared.contains(note.id())))
                        .toList(),
                page.nextCursor());
    }
}
