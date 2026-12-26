package com.veryplace.files.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** No storage service is connected, so there is no place for the file. */
public class FilesOffException extends ApiException {

    FilesOffException() {
        super(HttpStatus.FORBIDDEN, "FILES_OFF", "Files do not work at the moment. Try again later.");
    }
}
