package com.veryplace.bookmarks.internal.web;

import com.veryplace.access.MyAccess;
import com.veryplace.bookmarks.internal.persistence.BookmarkEntity;
import com.veryplace.collections.CollectionName;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A bookmark of the user who is logged in, or one that somebody shared.
 *
 * @param access what the user may do with it. Only the owner sees the collections and the tags
 * @param title from the user or from the website. Empty when both have none
 * @param description plain text. Empty when there is nothing more to say
 * @param lookingUp true while we ask the website for its title. Ask again in a moment
 * @param collectionIds the collections where this bookmark is, from A to Z
 */
record BookmarkResponse(
        UUID id,
        MyAccess access,
        String url,
        @Schema(nullable = true) String title,
        @Schema(nullable = true) String description,
        boolean lookingUp,
        List<UUID> collectionIds,
        Set<UUID> tagIds,
        Instant createdAt) {

    /** For an own bookmark. */
    static BookmarkResponse from(BookmarkEntity bookmark, Map<UUID, List<CollectionName>> inCollections) {
        return from(bookmark, MyAccess.TO_AN_OWN_THING, inCollections, bookmark.getTagIds());
    }

    /** For a bookmark of somebody else. */
    static BookmarkResponse from(BookmarkEntity bookmark, MyAccess access) {
        return from(bookmark, access, Map.of(), Set.of());
    }

    private static BookmarkResponse from(
            BookmarkEntity bookmark, MyAccess access, Map<UUID, List<CollectionName>> inCollections, Set<UUID> tagIds) {

        return new BookmarkResponse(
                bookmark.getId(),
                access,
                bookmark.getUrl(),
                bookmark.getTitle(),
                bookmark.getDescription(),
                bookmark.isLookingUp(),
                inCollections.getOrDefault(bookmark.getId(), List.of()).stream()
                        .map(CollectionName::id)
                        .toList(),
                tagIds,
                bookmark.getCreatedAt());
    }
}
