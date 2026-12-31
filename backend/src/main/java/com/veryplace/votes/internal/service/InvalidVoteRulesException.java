package com.veryplace.votes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidVoteRulesException extends ApiException {

    public InvalidVoteRulesException() {
        super(
                HttpStatus.BAD_REQUEST,
                "INVALID_VOTE_RULES",
                "A question needs 2 to 30 answers, and an end that is not over yet.");
    }
}
