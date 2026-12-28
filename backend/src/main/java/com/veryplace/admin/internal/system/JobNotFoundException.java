package com.veryplace.admin.internal.system;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

class JobNotFoundException extends ApiException {

    JobNotFoundException() {
        super(HttpStatus.NOT_FOUND, "JOB_NOT_FOUND", "This background job does not exist.");
    }
}
