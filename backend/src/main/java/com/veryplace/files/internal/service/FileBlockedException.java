package com.veryplace.files.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** VeryPlace blocked a link to a file with exactly this content. It does not matter whose file it was. */
public class FileBlockedException extends ApiException {

    FileBlockedException() {
        super(HttpStatus.FORBIDDEN, "FILE_BLOCKED", "This file may be harmful, so nobody can share it.");
    }
}
