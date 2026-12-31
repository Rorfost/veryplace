package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class SenderLimitException extends ApiException {

    public SenderLimitException() {
        super(HttpStatus.CONFLICT, "SENDER_LIMIT_REACHED", "You added as much as the owner allows for one person.");
    }
}
