package com.veryplace.files.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** The key is too old, or it never existed. */
public class DownloadEndedException extends ApiException {

    DownloadEndedException() {
        super(HttpStatus.GONE, "DOWNLOAD_ENDED", "This download does not work any more. Open the shared link again.");
    }
}
