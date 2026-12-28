package com.veryplace.sharing.internal.secrets;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class InvalidSecretEndDateException extends ApiException {

    InvalidSecretEndDateException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_SECRET_END_DATE", "Choose an end date in the next 30 days.");
    }
}
