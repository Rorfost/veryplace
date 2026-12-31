package com.veryplace.votes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class VoteEndedException extends ApiException {

    public VoteEndedException() {
        super(HttpStatus.CONFLICT, "VOTE_ENDED", "This vote has ended.");
    }
}
