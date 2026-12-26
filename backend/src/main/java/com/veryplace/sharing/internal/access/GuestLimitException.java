package com.veryplace.sharing.internal.access;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class GuestLimitException extends ApiException {

    GuestLimitException() {
        super(
                HttpStatus.TOO_MANY_REQUESTS,
                "GUEST_LIMIT",
                "Your network shared too much without an account. Log in to share more, or try again later.");
    }
}
