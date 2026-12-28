package com.veryplace.notes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class TooManyNoteFoldersException extends ApiException {

    TooManyNoteFoldersException() {
        super(
                HttpStatus.CONFLICT,
                "TOO_MANY_NOTE_FOLDERS",
                "You can have up to 200 folders. Delete one that you do not need.");
    }
}
