package com.veryplace.files.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Only its owner gets this answer. For everyone else, the file does not exist. */
public class FileNotSharedException extends ApiException {

    FileNotSharedException() {
        super(HttpStatus.NOT_FOUND, "FILE_NOT_SHARED", "This file has no link. Share it first.");
    }
}
