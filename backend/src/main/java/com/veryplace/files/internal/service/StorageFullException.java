package com.veryplace.files.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** The whole app has no space left. {@link UsageWarnings} told the team before. */
public class StorageFullException extends ApiException {

    StorageFullException() {
        super(
                HttpStatus.CONFLICT,
                "STORAGE_FULL",
                "VeryPlace has no space for new files right now. All files that you already have are safe. Try again in a"
                        + " few days.");
    }
}
