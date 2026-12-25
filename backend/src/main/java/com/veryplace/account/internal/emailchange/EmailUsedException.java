package com.veryplace.account.internal.emailchange;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Safe to say, because only someone who can read this inbox has the link. */
class EmailUsedException extends ApiException {

    EmailUsedException() {
        super(
                HttpStatus.CONFLICT,
                "EMAIL_USED",
                "This email address now belongs to another account, so it cannot come back to this one.");
    }
}
