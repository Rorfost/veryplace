package com.veryplace.notes;

/**
 * How many notes one user has.
 *
 * @param notes what the user sees, without the trash
 */
public record UserNoteNumbers(long notes, long notesInTheTrash) {}
