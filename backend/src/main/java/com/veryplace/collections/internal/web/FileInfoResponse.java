package com.veryplace.collections.internal.web;

import com.veryplace.collections.Thing;

/** @param contentType such as "image/png". Only for an icon, because nobody checked it */
record FileInfoResponse(String contentType, long sizeBytes) {

    static FileInfoResponse from(Thing.FileInfo file) {
        return file == null ? null : new FileInfoResponse(file.contentType(), file.sizeBytes());
    }
}
