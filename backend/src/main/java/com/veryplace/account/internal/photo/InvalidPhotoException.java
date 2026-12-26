package com.veryplace.account.internal.photo;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class InvalidPhotoException extends ApiException {

    InvalidPhotoException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_PHOTO", "This picture does not work. Choose another one.");
    }
}
