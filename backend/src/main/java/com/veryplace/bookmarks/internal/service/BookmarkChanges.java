package com.veryplace.bookmarks.internal.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * What changes in a bookmark. {@code null} changes nothing.
 *
 * @param url as the user typed it
 * @param title an empty one removes the title, and then we ask the website again
 * @param description an empty one removes the description
 * @param folderId an empty one takes the bookmark out of its folder
 * @param tagIds all tags that the bookmark has after that. Tags that are gone are left out
 */
public record BookmarkChanges(
        String url, Optional<String> title, Optional<String> description, Optional<UUID> folderId, List<UUID> tagIds) {}
