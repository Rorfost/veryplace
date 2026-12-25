package com.veryplace.sharing.internal.access;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class WrongSharePasswordException extends ApiException {

    WrongSharePasswordException() {
        super(HttpStatus.BAD_REQUEST, "WRONG_SHARE_PASSWORD", "This password is not correct. Check it and try again.");
    }
}
