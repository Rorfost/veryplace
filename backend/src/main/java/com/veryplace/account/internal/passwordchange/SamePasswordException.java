package com.veryplace.account.internal.passwordchange;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class SamePasswordException extends ApiException {

    SamePasswordException() {
        super(HttpStatus.BAD_REQUEST, "SAME_PASSWORD", "This is already your password. Choose another one.");
    }
}
