package com.veryplace.feedback.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** The message has no picture, or the picture was too old. */
public class ScreenshotNotFoundException extends ApiException {

    public ScreenshotNotFoundException() {
        super(HttpStatus.NOT_FOUND, "SCREENSHOT_NOT_FOUND", "This message has no picture.");
    }
}
