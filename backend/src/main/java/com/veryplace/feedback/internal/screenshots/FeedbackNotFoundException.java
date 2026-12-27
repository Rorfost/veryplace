package com.veryplace.feedback.internal.screenshots;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** It does not exist, it belongs to another user, or it is too old for a screenshot. */
class FeedbackNotFoundException extends ApiException {

    FeedbackNotFoundException() {
        super(HttpStatus.NOT_FOUND, "FEEDBACK_NOT_FOUND", "This message does not exist, or it is too old.");
    }
}
