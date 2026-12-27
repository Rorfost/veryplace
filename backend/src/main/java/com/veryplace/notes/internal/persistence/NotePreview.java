package com.veryplace.notes.internal.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * What a list shows of one note.
 *
 * @param title empty when the note has no title
 * @param preview the start of the text
 * @param folderId empty when the note is in no folder
 */
public record NotePreview(
        UUID id,
        String title,
        String preview,
        UUID folderId,
        List<UUID> tagIds,
        boolean pinned,
        Instant createdAt,
        Instant changedAt) {}
