package com.veryplace.common;

import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

/** Also tells the app in the {@code Retry-After} header how many seconds to wait. */
public class TooManyRequestsException extends ApiException {

    public TooManyRequestsException(Duration wait) {
        super(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_REQUESTS", "Too many tries. Wait a few minutes and try again.");

        // Rounds up, because 0 would mean "try again now".
        getHeaders().set(HttpHeaders.RETRY_AFTER, String.valueOf(wait.toSeconds() + 1));
    }
}
