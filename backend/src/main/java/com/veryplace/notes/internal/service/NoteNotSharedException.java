package com.veryplace.notes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Only its owner gets this answer. For everyone else, the note does not exist. */
public class NoteNotSharedException extends ApiException {

    NoteNotSharedException() {
        super(HttpStatus.NOT_FOUND, "NOTE_NOT_SHARED", "This note has no link. Share it first.");
    }
}
