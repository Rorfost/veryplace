package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class SenderNameNeededException extends ApiException {

    public SenderNameNeededException() {
        super(HttpStatus.UNPROCESSABLE_CONTENT, "SENDER_NAME_NEEDED", "Tell the owner your name.");
    }
}
