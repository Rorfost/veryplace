package com.veryplace.notes.internal.persistence;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The notes of one user in a list. The database sends only the start of each text, because 20 long ones are slow. */
@Repository
@RequiredArgsConstructor
public class NoteList {

    private static final int PREVIEW_LENGTH = 200;

    private final JdbcClient jdbc;

    /**
     * First the pinned notes, then the ones that changed last.
     *
     * @param cursor the last note of the page before. Empty for the first page
     */
    public List<NotePreview> find(UUID accountId, NoteFilter filter, UUID cursor, int max) {
        return jdbc.sql("""
                        SELECT id, title, left(text, :previewLength) AS preview, folder_id, pinned, created_at, changed_at
                        FROM notes
                        WHERE account_id = :accountId AND deleted_at IS NULL
                            AND (CAST(:folderId AS UUID) IS NULL OR folder_id = :folderId)
                            AND (CAST(:cursor AS UUID) IS NULL OR (pinned, changed_at, id) < (
                                SELECT pinned, changed_at, id FROM notes
                                WHERE id = :cursor AND account_id = :accountId))
                        ORDER BY pinned DESC, changed_at DESC, id DESC
                        LIMIT :max
                        """)
                .param("previewLength", PREVIEW_LENGTH)
                .param("accountId", accountId)
                .param("folderId", filter.folderId())
                .param("cursor", cursor)
                .param("max", max)
                .query(NotePreview.class)
                .list();
    }
}
