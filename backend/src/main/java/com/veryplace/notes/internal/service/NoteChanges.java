package com.veryplace.notes.internal.service;

import java.util.List;
import java.util.UUID;

/**
 * Changes how the owner finds a note, and not its text. {@code null} changes nothing.
 *
 * @param tagIds all tags that the note has from now on. Tags that are gone are left out
 */
public record NoteChanges(Boolean pinned, List<UUID> tagIds) {}
