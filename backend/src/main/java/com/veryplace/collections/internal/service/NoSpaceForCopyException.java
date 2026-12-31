package com.veryplace.collections.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

public class NoSpaceForCopyException extends ApiException {

    NoSpaceForCopyException() {
        super(
                HttpStatus.CONFLICT,
                "NO_SPACE_FOR_COPY",
                "You do not have enough space for this file. Delete files that you do not need, also from the trash.");
    }
}
