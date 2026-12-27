package com.veryplace.notes.internal.web;

import jakarta.validation.constraints.NotNull;

/**
 * Where the note is, and not its text.
 *
 * @param pinned true keeps the note at the top of the list
 */
record UpdateNoteRequest(@NotNull Boolean pinned) {}
