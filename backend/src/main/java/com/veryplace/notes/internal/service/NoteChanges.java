package com.veryplace.notes.internal.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Changes where a note is, and not its text. {@code null} changes nothing.
 *
 * @param folderId an empty one takes the note out of its folder
 * @param tagIds all tags that the note has from now on. Tags that are gone are left out
 */
public record NoteChanges(Boolean pinned, Optional<UUID> folderId, List<UUID> tagIds) {}
