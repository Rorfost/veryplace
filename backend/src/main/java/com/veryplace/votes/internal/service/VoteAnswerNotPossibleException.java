package com.veryplace.votes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class VoteAnswerNotPossibleException extends ApiException {

    public VoteAnswerNotPossibleException() {
        super(
                HttpStatus.CONFLICT,
                "VOTE_ANSWER_NOT_POSSIBLE",
                "This answer is there already, or the question has 30 answers.");
    }
}
