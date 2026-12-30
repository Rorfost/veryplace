package com.veryplace.bookmarks.internal.service;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Component;

/** One request to the database for many bookmarks. */
@Component
@RequiredArgsConstructor
class BookmarkImporter {

    /** The first one of the file gets the highest ID, so it is also the first one in the list. */
    private static final String INSERT = """
            INSERT INTO bookmarks (account_id, url, title, description)
            SELECT :accountId, url, title, description
            FROM unnest(:urls, :titles, :descriptions) WITH ORDINALITY AS added (url, title, description, position)
            ORDER BY position DESC
            ON CONFLICT (account_id, url) WHERE deleted_at IS NULL AND NOT added_by_other DO NOTHING
            """;

    private final JdbcClient jdbc;

    /** @param bookmarks with clean addresses. The tags do not count */
    void insert(UUID accountId, List<NewBookmark> bookmarks) {
        jdbc.sql(INSERT)
                .param("accountId", accountId)
                .param("urls", arrayOf(bookmarks, NewBookmark::url))
                .param("titles", arrayOf(bookmarks, NewBookmark::title))
                .param("descriptions", arrayOf(bookmarks, NewBookmark::description))
                .update();
    }

    /** The bookmark of each address that this user has. Not the ones in the trash. */
    Map<String, UUID> findIds(UUID accountId, Collection<String> urls) {
        Map<String, UUID> ids = new HashMap<>();

        jdbc.sql("""
                        SELECT url, id FROM bookmarks
                        WHERE account_id = :accountId AND url = ANY(:urls) AND deleted_at IS NULL AND NOT added_by_other
                        """)
                .param("accountId", accountId)
                .param("urls", new SqlArrayValue("text", urls.toArray()))
                .query(row -> {
                    ids.put(row.getString("url"), row.getObject("id", UUID.class));
                });

        return ids;
    }

    private static SqlArrayValue arrayOf(List<NewBookmark> bookmarks, Function<NewBookmark, Object> field) {
        return new SqlArrayValue("text", bookmarks.stream().map(field).toArray());
    }
}
