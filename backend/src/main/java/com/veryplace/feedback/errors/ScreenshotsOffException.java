package com.veryplace.feedback.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** No storage service is connected. */
public class ScreenshotsOffException extends ApiException {

    public ScreenshotsOffException() {
        super(HttpStatus.FORBIDDEN, "SCREENSHOTS_OFF", "We cannot take pictures right now.");
    }
}
