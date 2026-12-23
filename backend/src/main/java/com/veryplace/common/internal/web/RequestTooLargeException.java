package com.veryplace.common.internal.web;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class RequestTooLargeException extends ApiException {

    RequestTooLargeException() {
        super(HttpStatus.CONTENT_TOO_LARGE, "REQUEST_TOO_LARGE", "This request is too large. Send less at once.");
    }
}
