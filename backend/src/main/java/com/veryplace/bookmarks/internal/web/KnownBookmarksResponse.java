package com.veryplace.bookmarks.internal.web;

import java.util.List;

/** @param known in the order of the request */
record KnownBookmarksResponse(List<Boolean> known) {}
