package com.veryplace.files;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class PictureNotFoundException extends ApiException {

    public PictureNotFoundException() {
        super(HttpStatus.NOT_FOUND, "PICTURE_NOT_FOUND", "This picture does not exist.");
    }
}
