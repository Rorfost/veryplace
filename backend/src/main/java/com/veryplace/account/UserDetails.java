package com.veryplace.account;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

/**
 * What the admin may know about an account. Never add a password, a code or the ID of a login here.
 *
 * @param oldUsernames they still belong to the user, because they can be in links
 * @param isEmailConfirmed nobody can log in before that
 * @param hasPassword false for people who only log in with Google
 * @param lastLoginAt empty when the last login is older than our security history
 * @param deletedAt empty when nobody deleted the account
 * @param restorableUntil until when the owner can restore a deleted account
 * @param blockedAt empty when the account is not blocked. The same is true for the reason
 */
public record UserDetails(
        User user,
        List<String> oldUsernames,
        boolean isEmailConfirmed,
        boolean hasPassword,
        boolean hasGoogleLogin,
        boolean hasPhoto,
        @Schema(nullable = true) Instant lastLoginAt,
        @Schema(nullable = true) Instant deletedAt,
        @Schema(nullable = true) Instant restorableUntil,
        @Schema(nullable = true) Instant blockedAt,
        @Schema(nullable = true) AccountBlockReason blockReason) {}
