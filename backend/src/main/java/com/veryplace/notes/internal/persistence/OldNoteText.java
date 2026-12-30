package com.veryplace.notes.internal.persistence;

import com.veryplace.notes.internal.format.NoteContent;

/** A whole older text, to look at it or to bring it back. */
public record OldNoteText(NoteVersion version, NoteContent content) {}
