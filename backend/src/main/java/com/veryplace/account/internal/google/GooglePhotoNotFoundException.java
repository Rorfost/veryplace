package com.veryplace.account.internal.google;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class GooglePhotoNotFoundException extends ApiException {

    GooglePhotoNotFoundException() {
        super(HttpStatus.NOT_FOUND, "GOOGLE_PHOTO_NOT_FOUND", "We could not get your photo from Google.");
    }
}
