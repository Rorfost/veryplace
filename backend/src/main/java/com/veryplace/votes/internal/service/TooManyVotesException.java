package com.veryplace.votes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class TooManyVotesException extends ApiException {

    public TooManyVotesException() {
        super(HttpStatus.CONFLICT, "TOO_MANY_VOTES", "A collection can have up to 20 votes. Delete an old one first.");
    }
}
