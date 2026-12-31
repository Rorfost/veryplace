package com.veryplace.notes.internal.service;

import com.veryplace.notes.internal.format.NoteContent;
import java.util.List;
import java.util.UUID;

/**
 * A note that is not saved yet. A tag that is gone does not matter, because the text is more important.
 *
 * @param id a new ID from the browser, so sending the same note again never saves it two times
 * @param title empty for no title
 */
public record NewNote(UUID id, List<UUID> tagIds, String title, NoteContent content) {}
