package com.veryplace.admin.internal.history;

import com.veryplace.account.AccountBlockReason;
import java.util.UUID;

/**
 * Something that the admin just did.
 *
 * @param accountId whom it was about. {@code null} when it was about nobody, or when somebody without an account shared
 *     a reported item
 * @param reason {@code null} when the admin did not stop anything
 * @param note {@code null} when the admin wrote nothing
 * @param username only for a username that the admin took away, banned or allowed again
 * @param reportCaseId only for a decision about a report
 * @param job only for a background job that the admin started
 */
public record AdminAction(
        UUID adminId,
        AdminActionKind kind,
        UUID accountId,
        AccountBlockReason reason,
        String note,
        String username,
        UUID reportCaseId,
        String job) {

    public static AdminAction aboutUser(
            UUID adminId,
            AdminActionKind kind,
            UUID accountId,
            AccountBlockReason reason,
            String note,
            String username) {
        return new AdminAction(adminId, kind, accountId, reason, note, username, null, null);
    }

    public static AdminAction aboutReport(
            UUID adminId, AdminActionKind kind, UUID ownerId, AccountBlockReason reason, UUID reportCaseId) {
        return new AdminAction(adminId, kind, ownerId, reason, null, null, reportCaseId, null);
    }

    /** Something that changes the app for everybody. */
    public static AdminAction aboutApp(UUID adminId, AdminActionKind kind, String note) {
        return new AdminAction(adminId, kind, null, null, note, null, null, null);
    }

    /** A username that belongs to nobody. */
    public static AdminAction aboutUsername(UUID adminId, AdminActionKind kind, String username) {
        return new AdminAction(adminId, kind, null, null, null, username, null, null);
    }

    /** @param job {@code null} when it was not about one job */
    public static AdminAction aboutJobs(UUID adminId, AdminActionKind kind, String job) {
        return new AdminAction(adminId, kind, null, null, null, null, null, job);
    }
}
