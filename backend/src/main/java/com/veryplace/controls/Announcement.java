package com.veryplace.controls;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

/**
 * @param shownUntil empty when it stays until the admin removes it
 * @param createdAt a new message has another time, so the website knows that a user did not close it yet
 */
public record Announcement(
        AnnouncementKind kind,
        String text,
        @Schema(nullable = true) Instant shownUntil,
        Instant createdAt) {}
