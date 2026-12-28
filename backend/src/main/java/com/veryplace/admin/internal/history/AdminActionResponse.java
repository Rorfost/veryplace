package com.veryplace.admin.internal.history;

import com.veryplace.account.AccountBlockReason;
import com.veryplace.account.User;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * @param admin who did it. Empty when this account does not exist anymore
 * @param user whom it was about. Empty when this account does not exist anymore, or never had one
 * @param reason why the admin stopped something
 * @param note what the admin wrote about it
 * @param username the one that the admin took away
 * @param reportCaseId the reported item that the admin decided about
 * @param job the background job that the admin started
 */
record AdminActionResponse(
        UUID id,
        AdminActionKind kind,
        @Schema(nullable = true) User admin,
        @Schema(nullable = true) User user,
        @Schema(nullable = true) AccountBlockReason reason,
        @Schema(nullable = true) String note,
        @Schema(nullable = true) String username,
        @Schema(nullable = true) UUID reportCaseId,
        @Schema(nullable = true) String job,
        Instant createdAt) {}
