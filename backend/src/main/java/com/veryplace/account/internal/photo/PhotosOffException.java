package com.veryplace.account.internal.photo;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** No storage service is connected. */
class PhotosOffException extends ApiException {

    PhotosOffException() {
        super(HttpStatus.FORBIDDEN, "PHOTOS_OFF", "Photos are turned off right now.");
    }
}
