package com.veryplace.bookmarks.internal.service;

import com.veryplace.bookmarks.internal.persistence.BookmarkRepository;
import com.veryplace.tags.TagDeleted;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Takes a deleted tag off all bookmarks. */
@Component
@RequiredArgsConstructor
class DeletedTagsOfBookmarks {

    private final BookmarkRepository bookmarks;

    /** In the same transaction. So a bookmark never has a tag that is gone. */
    @EventListener
    void takeOffAllBookmarks(TagDeleted event) {
        bookmarks.takeTagOffAllBookmarks(event.tagId());
    }
}
