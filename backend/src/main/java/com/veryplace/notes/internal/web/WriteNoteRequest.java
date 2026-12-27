package com.veryplace.notes.internal.web;

import com.veryplace.common.UserInput;
import com.veryplace.notes.internal.format.NoteContent;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Optional;
import tools.jackson.databind.JsonNode;

/**
 * A field that the request does not have stays the same. {@code null} removes the title.
 *
 * @param version the version of the note that the user had on the screen while writing
 */
record WriteNoteRequest(
        @NotNull Integer version,

        @Schema(nullable = true)
        Optional<@Size(max = NoteRules.MAX_TITLE, message = NoteRules.TITLE_MESSAGE) String> title,

        @Schema(
                types = "object",
                additionalProperties = Schema.AdditionalPropertiesValue.TRUE,
                description = NoteRules.CONTENT)
        JsonNode content) {

    WriteNoteRequest {
        if (title != null) {
            title = title.map(UserInput::onOneLine);
        }
    }

    /** Empty when the request changes only the title. */
    NoteContent readContent() {
        return content == null ? null : NoteContent.read(content);
    }

    /** Leaves out the title and the text, because this could appear in the logs. */
    @Override
    public String toString() {
        return "WriteNoteRequest[hidden]";
    }
}
