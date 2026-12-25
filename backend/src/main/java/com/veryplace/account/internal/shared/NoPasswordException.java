package com.veryplace.account.internal.shared;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** For people who only log in with Google. The link proves that the email is theirs. */
public class NoPasswordException extends ApiException {

    public NoPasswordException() {
        super(HttpStatus.CONFLICT, "NO_PASSWORD", "You have no password yet. We can send you a link to choose one.");
    }
}
