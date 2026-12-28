package com.veryplace.files.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class DailyUploadLimitException extends ApiException {

    DailyUploadLimitException() {
        super(
                HttpStatus.TOO_MANY_REQUESTS,
                "UPLOAD_LIMIT_REACHED",
                "You can upload 200 MB in one day. Try again tomorrow.");
    }
}
