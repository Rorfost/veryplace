package com.veryplace.sharing.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidOpeningDateException extends ApiException {

    public InvalidOpeningDateException() {
        super(
                HttpStatus.BAD_REQUEST,
                "INVALID_OPENING_DATE",
                "The link must open in the next 10 years, and before it stops working.");
    }
}
