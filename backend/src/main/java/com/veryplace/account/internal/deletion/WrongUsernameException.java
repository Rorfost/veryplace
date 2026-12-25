package com.veryplace.account.internal.deletion;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class WrongUsernameException extends ApiException {

    WrongUsernameException() {
        super(HttpStatus.BAD_REQUEST, "WRONG_USERNAME", "This is not your username. Try again.");
    }
}
