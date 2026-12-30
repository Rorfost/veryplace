package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class WorkNotFoundException extends ApiException {

    public WorkNotFoundException() {
        super(HttpStatus.NOT_FOUND, "WORK_NOT_FOUND", "Nobody has this thing now.");
    }
}
