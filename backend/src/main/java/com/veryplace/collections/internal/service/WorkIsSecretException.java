package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class WorkIsSecretException extends ApiException {

    public WorkIsSecretException() {
        super(HttpStatus.CONFLICT, "WORK_IS_SECRET", "This is a secret list, so nobody can give or check work here.");
    }
}
