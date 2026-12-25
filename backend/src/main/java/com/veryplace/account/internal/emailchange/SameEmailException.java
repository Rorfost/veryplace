package com.veryplace.account.internal.emailchange;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class SameEmailException extends ApiException {

    SameEmailException() {
        super(HttpStatus.BAD_REQUEST, "SAME_EMAIL", "This is already your email. Enter a different one.");
    }
}
