package com.veryplace.notes.internal.persistence;

import com.veryplace.notes.internal.format.NoteContent;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The older texts of notes. Whoever calls it has checked the note before. */
@Repository
@RequiredArgsConstructor
public class NoteVersionRepository {

    private static final int START_OF_THE_TEXT = 200;

    private final JdbcClient jdbc;

    /** Copies what is in the database now. So call it before the new text is there. */
    public void add(UUID noteId, boolean isReplacedByOther) {
        jdbc.sql("""
                        INSERT INTO note_versions
                            (note_id, title, content, text, written_by, written_at, replaced_by_other)
                        SELECT id, title, content, text, written_by, changed_at, ? FROM notes WHERE id = ?
                        """).params(isReplacedByOther, noteId).update();
    }

    /** True when the note is older than this time, and has no version that is newer. */
    public boolean isNextOneDue(UUID noteId, Duration time) {
        return jdbc.sql("""
                        SELECT created_at <= :before AND NOT EXISTS (
                            SELECT 1 FROM note_versions WHERE note_id = :noteId AND replaced_at > :before)
                        FROM notes WHERE id = :noteId
                        """)
                .param("noteId", noteId)
                .param("before", Timestamp.from(Instant.now().minus(time)))
                .query(Boolean.class)
                .single();
    }

    /** The newest is first. */
    public List<NoteVersion> findAll(UUID noteId) {
        return jdbc.sql("""
                        SELECT id, title, left(text, %d) AS text, written_by, written_at
                        FROM note_versions WHERE note_id = ? ORDER BY replaced_at DESC, id DESC
                        """.formatted(START_OF_THE_TEXT))
                .param(noteId)
                .query(NoteVersion.class)
                .list();
    }

    public Optional<OldNoteText> find(UUID noteId, UUID versionId) {
        return jdbc.sql("""
                        SELECT id, title, content, text, written_by, written_at
                        FROM note_versions WHERE note_id = ? AND id = ?
                        """)
                .params(noteId, versionId)
                .query(NoteVersionRepository::toOldText)
                .optional();
    }

    /** For the export. In the order of the IDs, so a text never comes two times. */
    public List<OldNoteText> findAfter(UUID ownerId, UUID after, int max) {
        return jdbc.sql("""
                        SELECT v.id, v.title, v.content, v.text, v.written_by, v.written_at
                        FROM note_versions v JOIN notes n ON n.id = v.note_id
                        WHERE n.account_id = ? AND n.deleted_at IS NULL AND v.id > ? ORDER BY v.id LIMIT ?
                        """)
                .params(ownerId, after, max)
                .query(NoteVersionRepository::toOldText)
                .list();
    }

    private static OldNoteText toOldText(ResultSet row, int number) throws SQLException {
        String text = row.getString("text");
        var version = new NoteVersion(
                row.getObject("id", UUID.class),
                row.getString("title"),
                text,
                row.getObject("written_by", UUID.class),
                row.getTimestamp("written_at").toInstant());

        return new OldNoteText(version, new NoteContent(row.getString("content"), text));
    }

    /** @return false when the note has no such version */
    public boolean delete(UUID noteId, UUID versionId) {
        return jdbc.sql("DELETE FROM note_versions WHERE note_id = ? AND id = ?")
                        .params(noteId, versionId)
                        .update()
                == 1;
    }

    public void deleteAll(UUID noteId) {
        jdbc.sql("DELETE FROM note_versions WHERE note_id = ?").param(noteId).update();
    }

    /** Keeps the newest ones. The last text of a person before somebody else changed it stays longer than all others. */
    public void deleteTooMany(UUID noteId, int max) {
        jdbc.sql("""
                        DELETE FROM note_versions WHERE id IN (
                            SELECT id FROM note_versions WHERE note_id = ?
                            ORDER BY replaced_by_other DESC, replaced_at DESC, id DESC OFFSET ?)
                        """).params(noteId, max).update();
    }

    public void deleteOlderThan(Instant time) {
        jdbc.sql("DELETE FROM note_versions WHERE replaced_at < ?")
                .param(Timestamp.from(time))
                .update();
    }
}
