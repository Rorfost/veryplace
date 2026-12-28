package com.veryplace.bookmarks.internal.web;

import com.veryplace.bookmarks.internal.service.SavedBookmark;

/** @param isNew false when the user had this website already. Then nothing changed */
record SavedBookmarkResponse(BookmarkResponse bookmark, boolean isNew) {

    static SavedBookmarkResponse from(SavedBookmark saved) {
        return new SavedBookmarkResponse(BookmarkResponse.from(saved.bookmark()), saved.isNew());
    }
}
