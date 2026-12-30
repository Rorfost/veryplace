package com.veryplace.access.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class SharedWithMeNotFoundException extends ApiException {

    public SharedWithMeNotFoundException() {
        super(HttpStatus.NOT_FOUND, "NOT_SHARED_WITH_ME", "Nobody shares this with you anymore.");
    }
}
