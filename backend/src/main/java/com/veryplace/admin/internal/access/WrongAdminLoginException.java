package com.veryplace.admin.internal.access;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class WrongAdminLoginException extends ApiException {

    WrongAdminLoginException() {
        super(
                HttpStatus.BAD_REQUEST,
                "WRONG_ADMIN_LOGIN",
                "The password or the code is wrong. Each code works only once, so wait for the next one.");
    }
}
