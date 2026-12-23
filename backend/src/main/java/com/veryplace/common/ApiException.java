package com.veryplace.common;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/**
 * An error that the user can understand and act on. Each module extends it for its own errors.
 *
 * <p>The user sees the detail, so say what to do next and never include private data.
 */
public abstract class ApiException extends ErrorResponseException {

    /**
     * @param status a 4xx status. The text of a 5xx error is always replaced with a general message.
     * @param code a fixed name, such as {@code EMAIL_ALREADY_USED}. Apps depend on it, so do not change it later.
     * @param detail the message for the user
     */
    protected ApiException(HttpStatus status, String code, String detail) {
        super(status, ProblemDetail.forStatusAndDetail(status, detail), null);
        getBody().setProperty("code", code);
    }
}
