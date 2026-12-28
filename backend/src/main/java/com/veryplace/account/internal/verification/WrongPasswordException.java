package com.veryplace.account.internal.verification;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class WrongPasswordException extends ApiException {

    WrongPasswordException() {
        super(
                HttpStatus.BAD_REQUEST,
                "WRONG_PASSWORD",
                "This is not the password from your last sign-up. Try again, or sign up again to choose a new one.");
    }
}
