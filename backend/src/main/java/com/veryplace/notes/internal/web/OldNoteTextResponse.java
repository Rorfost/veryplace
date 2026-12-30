package com.veryplace.notes.internal.web;

import com.fasterxml.jackson.annotation.JsonRawValue;
import com.veryplace.notes.internal.persistence.OldNoteText;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/** A whole older text of a note, to look at it. */
record OldNoteTextResponse(
        @Schema(nullable = true) String title,

        // It is JSON already.
        @JsonRawValue
        @Schema(
                types = "object",
                additionalProperties = Schema.AdditionalPropertiesValue.TRUE,
                description = NoteRules.CONTENT)
        String content,

        Instant writtenAt) {

    static OldNoteTextResponse from(OldNoteText old) {
        return new OldNoteTextResponse(
                old.version().title(), old.content().json(), old.version().writtenAt());
    }
}
