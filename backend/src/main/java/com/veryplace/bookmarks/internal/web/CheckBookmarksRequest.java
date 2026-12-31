package com.veryplace.bookmarks.internal.web;

import com.veryplace.bookmarks.internal.service.BookmarkImport;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

record CheckBookmarksRequest(
        @NotNull @Size(min = 1, max = BookmarkImport.MAX_CHECKS_AT_ONCE)
        List<@NotNull String> urls) {

    /** Leaves out everything, because this could appear in the logs. */
    @Override
    public String toString() {
        return "CheckBookmarksRequest[hidden]";
    }
}
