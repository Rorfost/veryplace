package com.veryplace.feedback.internal.screenshots;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** No storage service is connected. */
class ScreenshotsOffException extends ApiException {

    ScreenshotsOffException() {
        super(HttpStatus.FORBIDDEN, "SCREENSHOTS_OFF", "We cannot take pictures right now.");
    }
}
