package com.veryplace.account.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class WrongUsernameException extends ApiException {

    public WrongUsernameException() {
        super(HttpStatus.BAD_REQUEST, "WRONG_USERNAME", "This is not your username. Try again.");
    }
}
