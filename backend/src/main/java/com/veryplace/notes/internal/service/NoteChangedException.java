package com.veryplace.notes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** The user wrote in the same note on another device or in another tab. We never overwrite that text. */
public class NoteChangedException extends ApiException {

    NoteChangedException() {
        super(HttpStatus.CONFLICT, "NOTE_CHANGED", "This note has a newer text. Load it before you save yours.");
    }
}
