package com.veryplace.notes.internal.persistence;

import java.util.UUID;

/**
 * Which notes a list shows. An empty part does not matter.
 *
 * @param collectionId only the notes in this collection
 * @param tagId only the notes with this tag
 */
public record NoteFilter(UUID collectionId, UUID tagId) {}
