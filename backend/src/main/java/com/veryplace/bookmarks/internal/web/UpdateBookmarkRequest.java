package com.veryplace.bookmarks.internal.web;

import com.veryplace.bookmarks.internal.service.BookmarkChanges;
import com.veryplace.common.UserInput;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import java.util.Optional;

/**
 * A field that the request does not have stays the same.
 *
 * @param url may start without "https://"
 * @param title {@code null} removes the title, and then we ask the website again
 * @param description {@code null} removes the description
 */
record UpdateBookmarkRequest(
        @Size(min = 1, message = "must not be blank") String url,

        @Schema(nullable = true)
        Optional<@Size(max = BookmarkRules.MAX_TITLE, message = BookmarkRules.TITLE_MESSAGE) String> title,

        @Schema(nullable = true)
        Optional<@Size(max = BookmarkRules.MAX_DESCRIPTION, message = BookmarkRules.DESCRIPTION_MESSAGE) String>
                description) {

    UpdateBookmarkRequest {
        url = UserInput.removeSpacesAround(url);
        title = title == null ? null : title.map(UserInput::onOneLine);
        description = description == null ? null : description.map(UserInput::onManyLines);
    }

    BookmarkChanges toChanges() {
        return new BookmarkChanges(url, title, description);
    }

    /** Leaves out everything, because this could appear in the logs. */
    @Override
    public String toString() {
        return "UpdateBookmarkRequest[hidden]";
    }
}
