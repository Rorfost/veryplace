package com.veryplace.files.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class EmptyFileException extends ApiException {

    EmptyFileException() {
        super(HttpStatus.BAD_REQUEST, "FILE_EMPTY", "This file is empty. Choose another one.");
    }
}
