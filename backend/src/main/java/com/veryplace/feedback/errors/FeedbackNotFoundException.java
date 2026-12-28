package com.veryplace.feedback.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** It does not exist, it belongs to another user, or it is too old for a screenshot. */
public class FeedbackNotFoundException extends ApiException {

    public FeedbackNotFoundException() {
        super(HttpStatus.NOT_FOUND, "FEEDBACK_NOT_FOUND", "This message does not exist, or it is too old.");
    }
}
