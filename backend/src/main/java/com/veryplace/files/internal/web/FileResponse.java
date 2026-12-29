package com.veryplace.files.internal.web;

import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.service.FileDetails;
import com.veryplace.sharing.ShareResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * A file of the user who is logged in.
 *
 * @param contentType what the browser said during the upload, such as image/png. Use it only to choose an icon
 * @param share the link to the file. Empty when the file is private
 */
record FileResponse(
        UUID id,
        String name,
        String contentType,
        long sizeBytes,
        Instant createdAt,
        @Schema(nullable = true) ShareResponse share) {

    static FileResponse from(FileDetails details) {
        FileEntity file = details.file();

        return new FileResponse(
                file.getId(),
                file.getName(),
                file.getContentType(),
                file.getSizeBytes(),
                file.getCreatedAt(),
                ShareResponse.from(details.share()));
    }
}
