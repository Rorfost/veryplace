package com.veryplace.notes.internal.persistence;

import com.veryplace.notes.dashboard.RecentNote;
import com.veryplace.notes.dashboard.RecentNotes;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class RecentNoteList implements RecentNotes {

    private final JdbcClient jdbc;

    @Override
    public List<RecentNote> find(UUID accountId, int max) {
        String sql = """
                SELECT id, title, left(text, :previewLength) AS preview, changed_at
                FROM notes
                WHERE account_id = :accountId AND deleted_at IS NULL
                ORDER BY changed_at DESC, id DESC
                LIMIT :max
                """;

        return jdbc.sql(sql)
                .param("previewLength", NoteList.PREVIEW_LENGTH)
                .param("accountId", accountId)
                .param("max", max)
                .query((row, _) -> new RecentNote(
                        row.getObject("id", UUID.class),
                        row.getString("title"),
                        row.getString("preview"),
                        row.getTimestamp("changed_at").toInstant()))
                .list();
    }
}
