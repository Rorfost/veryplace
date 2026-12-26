package com.veryplace.sharing.internal.visitors;

import com.veryplace.sharing.SharedFile;

/**
 * A file that a visitor just opened.
 *
 * @param downloadUrl the browser gets the file here. It works for 10 minutes, also a second time after a broken download
 */
record OpenedFileResponse(String name, String contentType, long sizeBytes, String downloadUrl) {

    static OpenedFileResponse from(SharedFile file, String downloadUrl) {
        return new OpenedFileResponse(file.name(), file.contentType(), file.sizeBytes(), downloadUrl);
    }
}
