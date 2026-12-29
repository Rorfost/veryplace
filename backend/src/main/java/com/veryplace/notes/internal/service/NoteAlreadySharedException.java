package com.veryplace.notes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class NoteAlreadySharedException extends ApiException {

    NoteAlreadySharedException() {
        super(HttpStatus.CONFLICT, "NOTE_ALREADY_SHARED", "This note already has a link. Change that link instead.");
    }
}
