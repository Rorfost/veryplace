package com.veryplace.notes.internal.persistence;

import java.util.UUID;

/**
 * Which notes a list shows. An empty part does not matter.
 *
 * @param folderId only the notes in this folder
 */
public record NoteFilter(UUID folderId) {}
