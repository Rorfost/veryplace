package com.veryplace.sharing.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class NewAccountLimitException extends ApiException {

    public NewAccountLimitException() {
        super(
                HttpStatus.TOO_MANY_REQUESTS,
                "NEW_ACCOUNT_LIMIT",
                "New accounts can share 20 things in the first 24 hours. After that, you can share more.");
    }
}
