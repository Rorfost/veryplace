package com.veryplace.votes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class ReminderNotPossibleException extends ApiException {

    public ReminderNotPossibleException() {
        super(
                HttpStatus.CONFLICT,
                "VOTE_REMINDER_NOT_POSSIBLE",
                "You can remind people once, and only in an open vote with names.");
    }
}
