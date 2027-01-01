package com.veryplace.community.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** The other person blocked this user. */
public class FollowingNotPossibleException extends ApiException {

    public FollowingNotPossibleException() {
        super(HttpStatus.FORBIDDEN, "FOLLOWING_NOT_POSSIBLE", "You cannot follow this person.");
    }
}
