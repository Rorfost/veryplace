package com.veryplace.notes.internal.persistence;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The folders of one user, with the number of their notes. */
@Repository
@RequiredArgsConstructor
public class NoteFolderList {

    private final JdbcClient jdbc;

    /** From A to Z. */
    public List<NoteFolder> find(UUID accountId) {
        return jdbc.sql("""
                        SELECT f.id, f.name, count(n.id) AS notes
                        FROM note_folders f
                        LEFT JOIN notes n ON n.folder_id = f.id AND n.deleted_at IS NULL
                        WHERE f.account_id = :accountId
                        GROUP BY f.id
                        ORDER BY lower(f.name)
                        """)
                .param("accountId", accountId)
                .query(NoteFolder.class)
                .list();
    }
}
