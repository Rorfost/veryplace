package com.veryplace.account.errors;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class UserNotFoundException extends ApiException {

    public UserNotFoundException() {
        super(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "This user does not exist.");
    }
}
