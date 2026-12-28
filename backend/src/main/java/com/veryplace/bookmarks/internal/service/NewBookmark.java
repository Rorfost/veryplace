package com.veryplace.bookmarks.internal.service;

import java.util.List;
import java.util.UUID;

/**
 * A bookmark that is not saved yet.
 *
 * @param url as the user typed it
 * @param title empty when the website should say it
 * @param description empty when there is nothing more to say
 * @param folderId empty when the bookmark is in no folder. A folder that is gone counts as empty
 * @param tagIds tags that are gone are left out
 */
public record NewBookmark(String url, String title, String description, UUID folderId, List<UUID> tagIds) {}
