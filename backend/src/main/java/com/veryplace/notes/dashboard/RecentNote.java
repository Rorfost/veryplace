package com.veryplace.notes.dashboard;

import java.time.Instant;
import java.util.UUID;

/**
 * @param title empty when the note has no title
 * @param preview at most the first 200 characters, without a format
 */
public record RecentNote(UUID id, String title, String preview, Instant changedAt) {}
