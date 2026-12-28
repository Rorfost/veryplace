package com.veryplace.account.internal.shared;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class LeakedPasswordException extends ApiException {

    LeakedPasswordException() {
        super(HttpStatus.BAD_REQUEST, "LEAKED_PASSWORD", "This password was found in a data leak. Choose another one.");
    }
}
