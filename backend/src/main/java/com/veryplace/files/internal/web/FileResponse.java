package com.veryplace.files.internal.web;

import com.veryplace.access.MyAccess;
import com.veryplace.files.internal.persistence.FileEntity;
import com.veryplace.files.internal.service.FileDetails;
import com.veryplace.sharing.ShareResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * A file of the user who is logged in, or one that somebody shared.
 *
 * @param access what the user may do with it. Only the owner sees the link
 * @param contentType what the browser said during the upload, such as image/png. Use it only to choose an icon
 * @param share the link to the file. Empty when the file is private
 */
record FileResponse(
        UUID id,
        MyAccess access,
        String name,
        String contentType,
        long sizeBytes,
        Instant createdAt,
        @Schema(nullable = true) ShareResponse share) {

    /** For an own file. */
    static FileResponse from(FileDetails details) {
        return from(details, MyAccess.TO_AN_OWN_THING);
    }

    static FileResponse from(FileDetails details, MyAccess access) {
        FileEntity file = details.file();

        return new FileResponse(
                file.getId(),
                access,
                file.getName(),
                file.getContentType(),
                file.getSizeBytes(),
                file.getCreatedAt(),
                access.isToAnOwnThing() ? ShareResponse.from(details.share()) : null);
    }
}
