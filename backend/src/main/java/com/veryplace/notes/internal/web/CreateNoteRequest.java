package com.veryplace.notes.internal.web;

import com.veryplace.common.UserInput;
import com.veryplace.notes.internal.format.NoteContent;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/**
 * @param id a new random ID from the browser. When the answer gets lost, the browser can send the same note again, and
 *     we never save it two times. Without it, we choose one
 * @param folderId when this folder is gone, the note is in no folder
 * @param content without it, the note is empty
 */
record CreateNoteRequest(
        UUID id,

        UUID folderId,

        @Size(max = NoteRules.MAX_TITLE, message = NoteRules.TITLE_MESSAGE)
        String title,

        @Schema(
                types = "object",
                additionalProperties = Schema.AdditionalPropertiesValue.TRUE,
                description = NoteRules.CONTENT)
        JsonNode content) {

    CreateNoteRequest {
        id = id == null ? UUID.randomUUID() : id;
        title = UserInput.onOneLine(title);
    }

    NoteContent readContent() {
        return content == null ? NoteContent.EMPTY : NoteContent.read(content);
    }

    /** Leaves out the title and the text, because this could appear in the logs. */
    @Override
    public String toString() {
        return "CreateNoteRequest[hidden]";
    }
}
