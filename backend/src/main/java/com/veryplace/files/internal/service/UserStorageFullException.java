package com.veryplace.files.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** Only when the team turned on a limit for each user. */
public class UserStorageFullException extends ApiException {

    UserStorageFullException() {
        super(
                HttpStatus.CONFLICT,
                "YOUR_STORAGE_FULL",
                "Your space for files is full. Files in the trash still use space.");
    }
}
