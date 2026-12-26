package com.veryplace.files.internal.web;

import com.veryplace.files.internal.service.FilePage;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/** @param nextCursor send it back to get the next page. Empty on the last page */
record FilesResponse(
        List<FileResponse> items, @Schema(nullable = true) UUID nextCursor) {

    static FilesResponse from(FilePage page) {
        return new FilesResponse(page.files().stream().map(FileResponse::from).toList(), page.nextCursor());
    }
}
