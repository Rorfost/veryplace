package com.veryplace.notes.internal.web;

import com.fasterxml.jackson.annotation.JsonRawValue;
import com.veryplace.access.MyAccess;
import com.veryplace.notes.internal.persistence.NoteEntity;
import com.veryplace.sharing.ShareLink;
import com.veryplace.sharing.ShareResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A note of the user who is logged in, or one that somebody shared.
 *
 * @param access what the user may do with it. Only the owner sees the tags, the pin and the link
 * @param title empty when the note has no title
 * @param version send it back with a new text. So a text from another device is never lost
 * @param changedAt the last new title or text
 * @param share the link to the note. Empty when the note is private
 */
record NoteResponse(
        UUID id,
        MyAccess access,
        @Schema(nullable = true) String title,
        // It is JSON already.
        @JsonRawValue
        @Schema(
                types = "object",
                additionalProperties = Schema.AdditionalPropertiesValue.TRUE,
                description = NoteRules.CONTENT)
        String content,

        List<UUID> tagIds,
        boolean pinned,
        int version,
        Instant createdAt,
        Instant changedAt,
        @Schema(nullable = true) ShareResponse share) {

    /** @param share {@code null} for a private note */
    static NoteResponse from(NoteEntity note, ShareLink share) {
        return from(note, MyAccess.TO_AN_OWN_THING, share);
    }

    static NoteResponse from(NoteEntity note, MyAccess access, ShareLink share) {
        return new NoteResponse(
                note.getId(),
                access,
                note.getTitle(),
                note.getContent(),
                access.isToAnOwnThing() ? List.copyOf(note.getTagIds()) : List.of(),
                access.isToAnOwnThing() && note.isPinned(),
                note.getVersion(),
                note.getCreatedAt(),
                note.getChangedAt(),
                access.isToAnOwnThing() ? ShareResponse.from(share) : null);
    }
}
