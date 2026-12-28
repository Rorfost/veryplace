package com.veryplace.sharing.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidOpenLimitException extends ApiException {

    public InvalidOpenLimitException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_OPEN_LIMIT", "Choose a limit between 1 and 1,000,000 opens.");
    }
}
