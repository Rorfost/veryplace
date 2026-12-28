package com.veryplace.notes.internal.format;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Our own editor never sends such a note. */
public class InvalidNoteException extends ApiException {

    InvalidNoteException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_NOTE", "This note has a part that we do not know.");
    }
}
