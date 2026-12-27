package com.veryplace.notes.internal.service;

import com.veryplace.notes.internal.persistence.NotePreview;
import java.util.List;
import java.util.UUID;

/**
 * One page of the notes of a user.
 *
 * @param nextCursor asks for the next page. Empty on the last page
 */
public record NotePage(List<NotePreview> notes, UUID nextCursor) {}
