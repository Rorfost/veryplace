package com.veryplace.bookmarks.internal.web;

import java.util.List;
import java.util.UUID;

/** @param bookmarkIds in the order of the request. {@code null} for an address that is not a website */
record ImportedBookmarksResponse(List<UUID> bookmarkIds) {}
