package com.veryplace.notes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Also for the note of another user and for a note in the trash. */
public class NoteNotFoundException extends ApiException {

    NoteNotFoundException() {
        super(HttpStatus.NOT_FOUND, "NOTE_NOT_FOUND", "This note does not exist. Maybe it was deleted.");
    }
}
