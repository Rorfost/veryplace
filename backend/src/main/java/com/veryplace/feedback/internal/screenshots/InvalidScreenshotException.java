package com.veryplace.feedback.internal.screenshots;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class InvalidScreenshotException extends ApiException {

    InvalidScreenshotException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_SCREENSHOT", "This picture does not work. Choose another one.");
    }
}
