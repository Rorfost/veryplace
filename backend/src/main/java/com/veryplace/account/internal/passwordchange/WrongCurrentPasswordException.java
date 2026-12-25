package com.veryplace.account.internal.passwordchange;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class WrongCurrentPasswordException extends ApiException {

    WrongCurrentPasswordException() {
        super(HttpStatus.BAD_REQUEST, "WRONG_CURRENT_PASSWORD", "This is not your current password. Try again.");
    }
}
