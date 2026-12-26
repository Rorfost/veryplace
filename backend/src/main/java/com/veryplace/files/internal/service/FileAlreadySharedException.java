package com.veryplace.files.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class FileAlreadySharedException extends ApiException {

    FileAlreadySharedException() {
        super(HttpStatus.CONFLICT, "FILE_ALREADY_SHARED", "This file already has a link. Change that link instead.");
    }
}
