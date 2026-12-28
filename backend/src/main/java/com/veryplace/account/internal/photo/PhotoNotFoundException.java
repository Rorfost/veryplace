package com.veryplace.account.internal.photo;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class PhotoNotFoundException extends ApiException {

    PhotoNotFoundException() {
        super(HttpStatus.NOT_FOUND, "PHOTO_NOT_FOUND", "This photo does not exist.");
    }
}
