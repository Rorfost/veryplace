package com.veryplace.bookmarks.internal.web;

import com.veryplace.bookmarks.internal.persistence.BookmarkEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

/**
 * A bookmark of the user who is logged in.
 *
 * @param title from the user or from the website. Empty when both have none
 * @param description plain text. Empty when there is nothing more to say
 * @param lookingUp true while we ask the website for its title. Ask again in a moment
 */
record BookmarkResponse(
        UUID id,
        String url,
        @Schema(nullable = true) String title,
        @Schema(nullable = true) String description,
        boolean lookingUp,
        Instant createdAt) {

    static BookmarkResponse from(BookmarkEntity bookmark) {
        return new BookmarkResponse(
                bookmark.getId(),
                bookmark.getUrl(),
                bookmark.getTitle(),
                bookmark.getDescription(),
                bookmark.isLookingUp(),
                bookmark.getCreatedAt());
    }
}
