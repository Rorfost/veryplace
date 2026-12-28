package com.veryplace.bookmarks.internal.web;

import com.veryplace.bookmarks.internal.service.NewBookmark;
import com.veryplace.common.UserInput;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * @param url may start without "https://"
 * @param title leave it out, and the website says it
 * @param description more about the website, as plain text
 */
record SaveBookmarkRequest(
        @NotBlank String url,

        @Size(max = BookmarkRules.MAX_TITLE, message = BookmarkRules.TITLE_MESSAGE)
        String title,

        @Size(max = BookmarkRules.MAX_DESCRIPTION, message = BookmarkRules.DESCRIPTION_MESSAGE)
        String description) {

    SaveBookmarkRequest {
        url = UserInput.removeSpacesAround(url);
        title = UserInput.onOneLine(title);
        description = UserInput.onManyLines(description);
    }

    NewBookmark toNewBookmark() {
        return new NewBookmark(url, title, description);
    }

    /** Leaves out everything, because this could appear in the logs. */
    @Override
    public String toString() {
        return "SaveBookmarkRequest[hidden]";
    }
}
