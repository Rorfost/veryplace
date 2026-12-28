package com.veryplace.bookmarks.dashboard;

import java.time.Instant;
import java.util.UUID;

/**
 * @param title empty when the user and the website have none
 * @param lookingUp true while we ask the website for its title
 */
public record RecentBookmark(UUID id, String url, String title, boolean lookingUp, Instant createdAt) {}
