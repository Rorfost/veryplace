package com.veryplace.bookmarks.internal.service;

import com.veryplace.bookmarks.internal.persistence.BookmarkEntity;

/** @param isNew false when the user had this website already. Then nothing changed */
public record SavedBookmark(BookmarkEntity bookmark, boolean isNew) {}
