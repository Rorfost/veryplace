package com.veryplace.notes.internal.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * What a list shows of one note.
 *
 * @param title empty when the note has no title
 * @param preview the start of the text
 * @param found the text around the first found word. Empty without a search, and when only the title has the words
 * @param folderId empty when the note is in no folder
 */
public record NotePreview(
        UUID id,
        String title,
        String preview,
        String found,
        UUID folderId,
        List<UUID> tagIds,
        boolean pinned,
        Instant createdAt,
        Instant changedAt) {}
