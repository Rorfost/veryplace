package com.veryplace.notes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class NoteVersionNotFoundException extends ApiException {

    NoteVersionNotFoundException() {
        super(HttpStatus.NOT_FOUND, "NOTE_VERSION_NOT_FOUND", "This old version does not exist anymore.");
    }
}
