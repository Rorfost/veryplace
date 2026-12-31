package com.veryplace.bookmarks.internal.web;

import com.veryplace.bookmarks.internal.service.BookmarkImport;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** @param bookmarks tags do not count here */
record ImportBookmarksRequest(
        @NotNull @Size(min = 1, max = BookmarkImport.MAX_AT_ONCE)
        List<@Valid @NotNull SaveBookmarkRequest> bookmarks) {

    /** Leaves out everything, because this could appear in the logs. */
    @Override
    public String toString() {
        return "ImportBookmarksRequest[hidden]";
    }
}
