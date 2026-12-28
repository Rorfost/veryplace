package com.veryplace.bookmarks.internal.persistence;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The folders of one user, with the number of their bookmarks. */
@Repository
@RequiredArgsConstructor
public class BookmarkFolderList {

    private final JdbcClient jdbc;

    /** From A to Z. */
    public List<BookmarkFolder> find(UUID accountId) {
        return jdbc.sql("""
                        SELECT f.id, f.name, count(b.id) AS bookmarks
                        FROM bookmark_folders f
                        LEFT JOIN bookmarks b ON b.folder_id = f.id AND b.deleted_at IS NULL
                        WHERE f.account_id = :accountId
                        GROUP BY f.id
                        ORDER BY lower(f.name)
                        """)
                .param("accountId", accountId)
                .query(BookmarkFolder.class)
                .list();
    }
}
