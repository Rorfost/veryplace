package com.veryplace.notes.internal.web;

import com.veryplace.notes.internal.service.NotePage;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/** @param nextCursor send it back to get the next page. Empty on the last page */
record NotesResponse(
        List<NotePreviewResponse> items,
        @Schema(nullable = true) UUID nextCursor) {

    static NotesResponse from(NotePage page) {
        return new NotesResponse(
                page.notes().stream().map(NotePreviewResponse::from).toList(), page.nextCursor());
    }
}
