package com.veryplace.bookmarks.internal.web;

import com.veryplace.bookmarks.internal.service.BookmarkService;
import com.veryplace.bookmarks.internal.service.NewBookmark;
import com.veryplace.ownership.PrivateItem;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;

@TestComponent
public class BookmarkItem implements PrivateItem {

    private final BookmarkService bookmarks;

    BookmarkItem(BookmarkService bookmarks) {
        this.bookmarks = bookmarks;
    }

    @Override
    public String address() {
        return "/api/v1/bookmarks/{bookmarkId}";
    }

    /** With a title, so nobody opens the website. */
    @Override
    public String create(UUID ownerId) {
        var bookmark = new NewBookmark("https://a.example/" + UUID.randomUUID(), "Trains", null, null, List.of());

        return "/api/v1/bookmarks/"
                + bookmarks.save(ownerId, bookmark).bookmark().getId();
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of("PATCH /api/v1/bookmarks/{bookmarkId}", "{\"title\": \"Buses\"}");
    }
}
