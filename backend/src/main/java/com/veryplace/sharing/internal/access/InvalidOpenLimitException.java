package com.veryplace.sharing.internal.access;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidOpenLimitException extends ApiException {

    InvalidOpenLimitException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_OPEN_LIMIT", "Choose a limit between 1 and 1,000,000 opens.");
    }
}
