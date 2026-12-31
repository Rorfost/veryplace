package com.veryplace.account.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class UsernameInUseException extends ApiException {

    public UsernameInUseException() {
        super(
                HttpStatus.CONFLICT,
                "USERNAME_IN_USE",
                "This username belongs to somebody. Take it away on the page of this user.");
    }
}
