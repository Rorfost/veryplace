package com.veryplace.notes.internal.persistence;

import java.time.Instant;
import java.util.UUID;

/**
 * What a list shows of one note.
 *
 * @param title empty when the note has no title
 * @param preview the start of the text
 */
public record NotePreview(
        UUID id, String title, String preview, boolean pinned, Instant createdAt, Instant changedAt) {}
