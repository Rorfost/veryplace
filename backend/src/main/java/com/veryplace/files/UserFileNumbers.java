package com.veryplace.files;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * How many files one user has, and what they cost us.
 *
 * @param files what the user sees, without the trash
 * @param usedBytes the space of all files, together with the trash
 * @param trafficBytes uploads and downloads in 30 days, also the downloads of visitors
 * @param maxBytes how much space the user can have. Empty without a limit
 * @param hasOwnLimit the admin gave this user another limit than everybody else
 */
public record UserFileNumbers(
        long files,
        long filesInTheTrash,
        long usedBytes,
        long trafficBytes,
        @Schema(nullable = true) Long maxBytes,
        boolean hasOwnLimit) {}
