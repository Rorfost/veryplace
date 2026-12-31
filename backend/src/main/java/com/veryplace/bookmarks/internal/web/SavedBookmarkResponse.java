package com.veryplace.bookmarks.internal.web;

/** @param isNew false when the user had this website already. Then nothing changed */
record SavedBookmarkResponse(BookmarkResponse bookmark, boolean isNew) {}
