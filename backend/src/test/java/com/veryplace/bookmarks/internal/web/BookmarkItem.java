package com.veryplace.bookmarks.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.bookmarks.internal.service.BookmarkService;
import com.veryplace.bookmarks.internal.service.NewBookmark;
import com.veryplace.collections.TestCollections;
import com.veryplace.collections.ThingKind;
import com.veryplace.ownership.SharedPrivateItem;
import com.veryplace.ownership.SharedPrivateItem.Shared;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

@TestComponent
public class BookmarkItem implements SharedPrivateItem {

    private final BookmarkService bookmarks;
    private final JdbcClient jdbc;

    BookmarkItem(BookmarkService bookmarks, JdbcClient jdbc) {
        this.bookmarks = bookmarks;
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return "/api/v1/bookmarks/{bookmarkId}";
    }

    /** With a title, so nobody opens the website. */
    @Override
    public String create(UUID ownerId) {
        var bookmark = new NewBookmark("https://a.example/" + UUID.randomUUID(), "Trains", null, List.of());

        return "/api/v1/bookmarks/"
                + bookmarks.save(ownerId, bookmark, null).bookmark().getId();
    }

    @Override
    public Map<String, String> bodies() {
        return Map.of("PATCH /api/v1/bookmarks/{bookmarkId}", "{\"title\": \"Buses\"}");
    }

    @Override
    public Map<String, Right> rights() {
        return Map.of(
                "GET /api/v1/bookmarks/{bookmarkId}", Right.VIEW,
                "PATCH /api/v1/bookmarks/{bookmarkId}", Right.EDIT);
    }

    @Override
    public Shared sharedFor(String address, UUID ownerId) {
        return new Shared(
                AccessKind.COLLECTION,
                TestCollections.insertWith(jdbc, ownerId, ThingKind.BOOKMARK, SharedPrivateItem.lastIdOf(address)));
    }
}
