package com.veryplace.sharing.internal.visitors;

import com.veryplace.sharing.SharedFile;

/**
 * What a visitor sees of a file before the download.
 *
 * @param contentType such as "image/png". Only for an icon, because nobody checked it
 */
record SharedFileResponse(String name, String contentType, long sizeBytes) {

    static SharedFileResponse from(SharedFile file) {
        return new SharedFileResponse(file.name(), file.contentType(), file.sizeBytes());
    }
}
