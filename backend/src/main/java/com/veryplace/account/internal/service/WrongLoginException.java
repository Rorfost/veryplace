package com.veryplace.account.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Not 401, because that means "log in first" and the login page is already open. */
class WrongLoginException extends ApiException {

    WrongLoginException() {
        super(HttpStatus.BAD_REQUEST, "WRONG_LOGIN", "The email or password is not correct. Check both and try again.");
    }
}
