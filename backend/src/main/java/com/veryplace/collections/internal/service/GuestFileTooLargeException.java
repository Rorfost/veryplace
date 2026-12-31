package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class GuestFileTooLargeException extends ApiException {

    public GuestFileTooLargeException() {
        super(
                HttpStatus.CONTENT_TOO_LARGE,
                "FILE_TOO_LARGE_WITHOUT_ACCOUNT",
                "Without an account, a file can have up to 10 MB.");
    }
}
