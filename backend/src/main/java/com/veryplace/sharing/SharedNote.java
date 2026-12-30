package com.veryplace.sharing;

import java.time.Instant;

/**
 * What a visitor sees of a shared note. The folder, the tags and the pin say something about the owner, so they are not
 * here.
 *
 * @param title {@code null} when the note has no title
 * @param content the text with its format, as JSON
 * @param changedAt the last new title or text
 * @param canSaveCopy the owner lets people save an own copy
 */
public record SharedNote(String title, String content, Instant changedAt, boolean canSaveCopy) {}
