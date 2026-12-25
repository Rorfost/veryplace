package com.veryplace.sharing.internal.access;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidEndDateException extends ApiException {

    InvalidEndDateException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_END_DATE", "Choose an end date between 1 minute and 10 years from now.");
    }
}
