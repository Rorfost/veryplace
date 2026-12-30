package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class AlreadyTakenException extends ApiException {

    public AlreadyTakenException() {
        super(HttpStatus.CONFLICT, "ALREADY_TAKEN", "Somebody else was faster and took it.");
    }
}
