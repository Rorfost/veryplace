package com.veryplace.account.internal.passwordreset;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Someone forgot the password, but typed an email that nobody uses here. */
class NoAccountException extends ApiException {

    NoAccountException() {
        super(HttpStatus.NOT_FOUND, "NO_ACCOUNT", "There is no VeryPlace account with this email.");
    }
}
