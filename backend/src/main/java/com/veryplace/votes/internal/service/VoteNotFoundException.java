package com.veryplace.votes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class VoteNotFoundException extends ApiException {

    public VoteNotFoundException() {
        super(HttpStatus.NOT_FOUND, "VOTE_NOT_FOUND", "This vote does not exist.");
    }
}
