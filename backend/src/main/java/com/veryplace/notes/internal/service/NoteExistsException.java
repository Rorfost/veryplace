package com.veryplace.notes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Happens when the browser sends a new note again, because the first answer got lost on the way. */
public class NoteExistsException extends ApiException {

    NoteExistsException() {
        super(HttpStatus.CONFLICT, "NOTE_EXISTS", "This note is saved already.");
    }
}
