package com.veryplace.votes.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class NotMyVoteException extends ApiException {

    public NotMyVoteException() {
        super(
                HttpStatus.FORBIDDEN,
                "NOT_MY_VOTE",
                "Only the owner of the collection or the person who started this vote can do that.");
    }
}
