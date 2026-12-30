package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class TakingNotPossibleException extends ApiException {

    public TakingNotPossibleException() {
        super(HttpStatus.FORBIDDEN, "TAKING_NOT_POSSIBLE", "You cannot take something in this collection.");
    }
}
