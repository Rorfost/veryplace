package com.veryplace.bookmarks.internal.service;

import com.veryplace.search.SearchKind;
import com.veryplace.search.TableSearch;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Bookmarks for the search. The address is a part of the text only when the name does not show it already. */
@Component
class BookmarkSearch extends TableSearch {

    private static final String ITEMS = """
            SELECT id, account_id, %s AS name,
                concat_ws(E'\\n', description, CASE WHEN title IS NOT NULL THEN url END) AS text,
                url, created_at AS saved_at, search_words AS words
            FROM bookmarks
            WHERE deleted_at IS NULL
            """.formatted(BookmarkTrash.NAME);

    BookmarkSearch(JdbcClient jdbc) {
        super(jdbc, SearchKind.BOOKMARK, ITEMS);
    }
}
