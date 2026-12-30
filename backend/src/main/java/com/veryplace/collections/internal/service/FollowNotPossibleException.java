package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class FollowNotPossibleException extends ApiException {

    public FollowNotPossibleException() {
        super(HttpStatus.BAD_REQUEST, "FOLLOW_NOT_POSSIBLE", "You cannot follow this collection.");
    }
}
