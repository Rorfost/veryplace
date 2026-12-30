package com.veryplace.access;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** It does not say why, because the owner may have removed this person. */
public class CannotJoinException extends ApiException {

    public CannotJoinException() {
        super(HttpStatus.FORBIDDEN, "CANNOT_JOIN", "You can view this, but not edit it. Ask its owner.");
    }
}
