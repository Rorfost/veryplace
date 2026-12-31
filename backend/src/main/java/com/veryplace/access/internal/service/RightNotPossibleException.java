package com.veryplace.access.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class RightNotPossibleException extends ApiException {

    RightNotPossibleException() {
        super(HttpStatus.BAD_REQUEST, "RIGHT_NOT_POSSIBLE", "Other people can only view this, not edit it.");
    }
}
