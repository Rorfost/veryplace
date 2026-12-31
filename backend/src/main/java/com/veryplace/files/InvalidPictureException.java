package com.veryplace.files;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidPictureException extends ApiException {

    public InvalidPictureException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_PICTURE", "This picture does not work. Choose another one.");
    }
}
