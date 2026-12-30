package com.veryplace.collections.internal.web;

import com.veryplace.collections.WaitingFile;
import java.util.UUID;

/** @param contentType what the browser of the sender said. Never trust it */
record SentFileResponse(UUID id, String name, String contentType, long sizeBytes) {

    static SentFileResponse from(WaitingFile file) {
        return file == null ? null : new SentFileResponse(file.id(), file.name(), file.contentType(), file.sizeBytes());
    }
}
