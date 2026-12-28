package com.veryplace.bookmarks.internal.web;

import com.veryplace.bookmarks.internal.service.BookmarkChanges;
import com.veryplace.common.UserInput;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A field that the request does not have stays the same.
 *
 * @param url may start without "https://"
 * @param title {@code null} removes the title, and then we ask the website again
 * @param description {@code null} removes the description
 * @param folderId {@code null} takes the bookmark out of its folder
 * @param tagIds all tags that the bookmark has after that. Tags that are gone are left out
 */
record UpdateBookmarkRequest(
        @Size(min = 1, message = "must not be blank") String url,

        @Schema(nullable = true)
        Optional<@Size(max = BookmarkRules.MAX_TITLE, message = BookmarkRules.TITLE_MESSAGE) String> title,

        @Schema(nullable = true)
        Optional<@Size(max = BookmarkRules.MAX_DESCRIPTION, message = BookmarkRules.DESCRIPTION_MESSAGE) String>
                description,

        @Schema(nullable = true) Optional<UUID> folderId,

        @Size(max = BookmarkRules.MAX_TAGS, message = BookmarkRules.TAGS_MESSAGE)
        List<@NotNull UUID> tagIds) {

    UpdateBookmarkRequest {
        url = UserInput.removeSpacesAround(url);
        title = title == null ? null : title.map(UserInput::onOneLine);
        description = description == null ? null : description.map(UserInput::onManyLines);
    }

    BookmarkChanges toChanges() {
        return new BookmarkChanges(url, title, description, folderId, tagIds);
    }

    /** Leaves out everything, because this could appear in the logs. */
    @Override
    public String toString() {
        return "UpdateBookmarkRequest[hidden]";
    }
}
