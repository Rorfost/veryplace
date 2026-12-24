package com.veryplace.account.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class EmailNotConfirmedException extends ApiException {

    EmailNotConfirmedException() {
        super(
                HttpStatus.FORBIDDEN,
                "EMAIL_NOT_CONFIRMED",
                "Confirm your email first. Open the link that we sent you, or ask for a new one.");
    }
}
