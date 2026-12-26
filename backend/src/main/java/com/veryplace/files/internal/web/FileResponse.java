package com.veryplace.files.internal.web;

import com.veryplace.files.internal.persistence.FileEntity;
import java.time.Instant;
import java.util.UUID;

/**
 * A file of the user who is logged in.
 *
 * @param contentType what the browser said during the upload, such as image/png. Use it only to choose an icon
 */
record FileResponse(UUID id, String name, String contentType, long sizeBytes, Instant createdAt) {

    static FileResponse from(FileEntity file) {
        return new FileResponse(
                file.getId(), file.getName(), file.getContentType(), file.getSizeBytes(), file.getCreatedAt());
    }
}
