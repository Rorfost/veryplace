package com.veryplace.files.internal.service;

import com.veryplace.common.ApiException;
import org.springframework.http.HttpStatus;

/** The files of this user, or all files together, already used the traffic of today. See {@link FileDownloads}. */
public class DownloadLimitException extends ApiException {

    DownloadLimitException() {
        super(
                HttpStatus.TOO_MANY_REQUESTS,
                "DOWNLOAD_LIMIT_REACHED",
                "There were too many downloads today. Try again tomorrow.");
    }
}
