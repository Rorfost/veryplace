package com.veryplace.votes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class VoteNamesStayHiddenException extends ApiException {

    public VoteNamesStayHiddenException() {
        super(
                HttpStatus.CONFLICT,
                "VOTE_NAMES_STAY_HIDDEN",
                "People voted without names, so nobody can turn the names on or open the vote again.");
    }
}
