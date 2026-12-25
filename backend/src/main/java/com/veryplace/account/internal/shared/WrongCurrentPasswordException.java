package com.veryplace.account.internal.shared;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class WrongCurrentPasswordException extends ApiException {

    public WrongCurrentPasswordException() {
        super(HttpStatus.BAD_REQUEST, "WRONG_CURRENT_PASSWORD", "This is not your current password. Try again.");
    }
}
