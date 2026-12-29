package com.veryplace.bookmarks.internal.service;

import com.veryplace.collections.TableThings;
import com.veryplace.collections.ThingKind;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Bookmarks for a collection. */
@Component
class BookmarkThings extends TableThings {

    private static final String THINGS = """
            SELECT id, account_id, %s AS name, left(description, %d) AS text, url
            FROM bookmarks
            WHERE deleted_at IS NULL
            """.formatted(BookmarkTrash.NAME, TEXT_LENGTH);

    BookmarkThings(JdbcClient jdbc) {
        super(jdbc, ThingKind.BOOKMARK, THINGS);
    }
}
