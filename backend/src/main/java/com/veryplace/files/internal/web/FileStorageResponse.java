package com.veryplace.files.internal.web;

import com.veryplace.files.internal.service.FileUsage;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The space for the files of this user.
 *
 * @param enabled false when nobody can upload or download files now
 * @param usedBytes all files, together with the trash
 */
record FileStorageResponse(
        boolean enabled,
        long usedBytes,
        long trashBytes,

        @Schema(nullable = true, description = "Empty when this user has no limit.")
        Long maxBytes) {

    static FileStorageResponse from(FileUsage usage) {
        return new FileStorageResponse(usage.isOn(), usage.usedBytes(), usage.trashBytes(), usage.maxBytes());
    }
}
