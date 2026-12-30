package com.veryplace.votes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class VoteNotPossibleException extends ApiException {

    public VoteNotPossibleException() {
        super(
                HttpStatus.FORBIDDEN,
                "VOTE_NOT_POSSIBLE",
                "Only the people in the list of this collection can vote here.");
    }
}
