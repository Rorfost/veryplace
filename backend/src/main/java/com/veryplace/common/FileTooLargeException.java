package com.veryplace.common;

import org.springframework.http.HttpStatus;

/**
 * The server throws it while it reads an upload, for every address that takes a file. The limit is in application.yaml.
 */
public class FileTooLargeException extends ApiException {

    public FileTooLargeException() {
        super(HttpStatus.CONTENT_TOO_LARGE, "FILE_TOO_LARGE", "This file is too large. A file can have up to 20 MB.");
    }
}
