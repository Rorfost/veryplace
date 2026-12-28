package com.veryplace.tasks.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidReminderException extends ApiException {

    InvalidReminderException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_REMINDER", "This reminder needs a due date, or its own date and time.");
    }
}
