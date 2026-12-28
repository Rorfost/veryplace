package com.veryplace.bookmarks.internal.service;

import java.util.Optional;

/**
 * What changes in a bookmark. {@code null} changes nothing.
 *
 * @param url as the user typed it
 * @param title an empty one removes the title, and then we ask the website again
 * @param description an empty one removes the description
 */
public record BookmarkChanges(String url, Optional<String> title, Optional<String> description) {}
