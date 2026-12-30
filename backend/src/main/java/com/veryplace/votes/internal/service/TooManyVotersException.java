package com.veryplace.votes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class TooManyVotersException extends ApiException {

    public TooManyVotersException() {
        super(HttpStatus.CONFLICT, "TOO_MANY_VOTERS", "500 people voted already. More are not possible.");
    }
}
