package com.veryplace.notes.internal.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Optional;
import java.util.UUID;

/**
 * Where the note is, and not its text. A field that the request does not have stays the same.
 *
 * @param pinned true keeps the note at the top of the list
 * @param folderId {@code null} takes the note out of its folder
 */
record UpdateNoteRequest(
        Boolean pinned, @Schema(nullable = true) Optional<UUID> folderId) {}
