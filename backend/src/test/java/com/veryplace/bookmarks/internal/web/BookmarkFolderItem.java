package com.veryplace.bookmarks.internal.web;

import com.veryplace.bookmarks.internal.service.BookmarkFolderService;
import com.veryplace.ownership.PrivateItem;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;

@TestComponent
public class BookmarkFolderItem implements PrivateItem {

    private final BookmarkFolderService folders;

    BookmarkFolderItem(BookmarkFolderService folders) {
        this.folders = folders;
    }

    @Override
    public String address() {
        return "/api/v1/bookmark-folders/{folderId}";
    }

    /** Each one has another name, because a user can have a name only once. */
    @Override
    public String create(UUID ownerId) {
        return "/api/v1/bookmark-folders/"
                + folders.create(ownerId, "Trips " + UUID.randomUUID()).getId();
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of("PATCH /api/v1/bookmark-folders/{folderId}", "{\"name\": \"Work\"}");
    }
}
