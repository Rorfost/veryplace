package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidWorkReminderException extends ApiException {

    public InvalidWorkReminderException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_WORK_REMINDER", "Choose a time in the next 2 years.");
    }
}
