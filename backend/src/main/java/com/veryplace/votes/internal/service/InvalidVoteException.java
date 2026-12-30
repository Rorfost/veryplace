package com.veryplace.votes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidVoteException extends ApiException {

    public InvalidVoteException() {
        super(
                HttpStatus.BAD_REQUEST,
                "INVALID_VOTE",
                "Choose only answers that this vote has, and not more than it allows.");
    }
}
