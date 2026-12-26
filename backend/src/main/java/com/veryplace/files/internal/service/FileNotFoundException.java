package com.veryplace.files.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Also for the file of another user and for a file in the trash. */
public class FileNotFoundException extends ApiException {

    FileNotFoundException() {
        super(HttpStatus.NOT_FOUND, "FILE_NOT_FOUND", "This file does not exist. Maybe it was deleted.");
    }
}
