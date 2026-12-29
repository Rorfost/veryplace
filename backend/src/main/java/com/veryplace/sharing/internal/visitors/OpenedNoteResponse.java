package com.veryplace.sharing.internal.visitors;

import com.fasterxml.jackson.annotation.JsonRawValue;
import com.veryplace.sharing.SharedNote;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/**
 * A shared note, as it is now.
 *
 * @param title empty when the note has no title
 * @param changedAt the last new title or text
 */
record OpenedNoteResponse(
        @Schema(nullable = true) String title,
        // It is JSON already.
        @JsonRawValue
        @Schema(
                types = "object",
                additionalProperties = Schema.AdditionalPropertiesValue.TRUE,
                description = "The text with its format, in the same form as for the owner of the note.")
        String content,

        Instant changedAt) {

    static OpenedNoteResponse from(SharedNote note) {
        return new OpenedNoteResponse(note.title(), note.content(), note.changedAt());
    }
}
