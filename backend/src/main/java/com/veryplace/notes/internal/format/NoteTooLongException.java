package com.veryplace.notes.internal.format;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class NoteTooLongException extends ApiException {

    NoteTooLongException() {
        super(HttpStatus.BAD_REQUEST, "NOTE_TOO_LONG", "A note can have at most 100,000 characters.");
    }
}
