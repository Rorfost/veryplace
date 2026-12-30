package com.veryplace.sharing;

import com.fasterxml.jackson.annotation.JsonRawValue;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/**
 * A shared note as a visitor sees it now, alone or in a shared collection.
 *
 * @param title empty when the note has no title
 * @param changedAt the last new title or text
 * @param picturesAddress put the ID of a picture behind it. It works for this visitor, for 24 hours
 */
public record OpenedNoteResponse(
        @Schema(nullable = true) String title,
        // It is JSON already.
        @JsonRawValue
        @Schema(
                types = "object",
                additionalProperties = Schema.AdditionalPropertiesValue.TRUE,
                description = "The text with its format, in the same form as for the owner of the note.")
        String content,

        Instant changedAt,
        String picturesAddress) {

    public static OpenedNoteResponse from(SharedNote note, String picturesAddress) {
        return new OpenedNoteResponse(note.title(), note.content(), note.changedAt(), picturesAddress);
    }
}
