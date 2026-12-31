package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class WaitingListFullException extends ApiException {

    public WaitingListFullException() {
        super(
                HttpStatus.CONFLICT,
                "WAITING_LIST_FULL",
                "Too many things wait for the owner already. Try it again later.");
    }
}
