package com.veryplace.notes.internal.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The notes of one user in a list. The database sends only a part of each text, because 20 long ones are slow. */
@Repository
@RequiredArgsConstructor
public class NoteList {

    private static final int PREVIEW_LENGTH = 200;

    /** How much text a found word has before it. */
    private static final int BEFORE_THE_WORD = 30;

    /** What both lists need from a note, and which notes they show. */
    private static final String COLUMNS = """
            id, title, left(text, :previewLength) AS preview, folder_id, pinned, created_at, changed_at,
            ARRAY(SELECT tag_id FROM note_tags WHERE note_id = notes.id) AS tag_ids
            """;

    private static final String IS_WANTED = """
            account_id = :accountId AND deleted_at IS NULL
            AND (CAST(:folderId AS UUID) IS NULL OR folder_id = :folderId)
            AND (CAST(:tagId AS UUID) IS NULL OR EXISTS (
                SELECT 1 FROM note_tags WHERE note_id = notes.id AND tag_id = :tagId))
            """;

    /** At the start of a part that begins in the middle of a text. It is shorter than what comes before the found word. */
    private static final Pattern CUT_WORD = Pattern.compile("^\\S{0,%d}\\s+".formatted(BEFORE_THE_WORD - 1));

    private final JdbcClient jdbc;

    /**
     * First the pinned notes, then the ones that changed last.
     *
     * @param cursor the last note of the page before. Empty for the first page
     */
    public List<NotePreview> find(UUID accountId, NoteFilter filter, UUID cursor, int max) {
        String sql = """
                SELECT %s, NULL AS found, 0 AS found_at
                FROM notes
                WHERE %s
                    AND (CAST(:cursor AS UUID) IS NULL OR (pinned, changed_at, id) < (
                        SELECT pinned, changed_at, id FROM notes WHERE id = :cursor AND account_id = :accountId))
                ORDER BY pinned DESC, changed_at DESC, id DESC
                LIMIT :max
                """.formatted(COLUMNS, IS_WANTED);

        return start(sql, accountId, filter, cursor, max)
                .query(NoteList::toPreview)
                .list();
    }

    /**
     * The notes that have all words. First the ones with all of them in the title, then the ones that changed last.
     *
     * @param cursor the last note of the page before. Empty for the first page
     */
    public List<NotePreview> search(UUID accountId, NoteFilter filter, SearchWords words, UUID cursor, int max) {
        String sql = """
                SELECT %s, substr(text, greatest(1, found_at - :beforeTheWord), :previewLength) AS found, found_at
                FROM (
                    SELECT *, search_words @@ to_tsquery('simple', :titleQuery) AS in_title
                    FROM notes
                    WHERE %s
                        AND search_words @@ to_tsquery('simple', :query)
                        AND (CAST(:cursor AS UUID) IS NULL
                            OR (search_words @@ to_tsquery('simple', :titleQuery), changed_at, id) < (
                                SELECT search_words @@ to_tsquery('simple', :titleQuery), changed_at, id FROM notes
                                WHERE id = :cursor AND account_id = :accountId))
                    ORDER BY in_title DESC, changed_at DESC, id DESC
                    LIMIT :max
                ) AS notes
                CROSS JOIN LATERAL regexp_instr(text, :pattern, 1, 1, 0, 'i') AS found_at
                ORDER BY in_title DESC, changed_at DESC, id DESC
                """.formatted(COLUMNS, IS_WANTED);

        return start(sql, accountId, filter, cursor, max)
                .param("query", words.toQuery())
                .param("titleQuery", words.toTitleQuery())
                .param("pattern", words.toPattern())
                .param("beforeTheWord", BEFORE_THE_WORD)
                .query(NoteList::toPreview)
                .list();
    }

    private JdbcClient.StatementSpec start(String sql, UUID accountId, NoteFilter filter, UUID cursor, int max) {
        return jdbc.sql(sql)
                .param("previewLength", PREVIEW_LENGTH)
                .param("accountId", accountId)
                .param("folderId", filter.folderId())
                .param("tagId", filter.tagId())
                .param("cursor", cursor)
                .param("max", max);
    }

    private static NotePreview toPreview(ResultSet row, int number) throws SQLException {
        return new NotePreview(
                row.getObject("id", UUID.class),
                row.getString("title"),
                row.getString("preview"),
                toFound(row.getString("found"), row.getInt("found_at")),
                row.getObject("folder_id", UUID.class),
                List.of((UUID[]) row.getArray("tag_ids").getArray()),
                row.getBoolean("pinned"),
                row.getTimestamp("created_at").toInstant(),
                row.getTimestamp("changed_at").toInstant());
    }

    /**
     * @param text a part of the text, which can start in the middle of a word
     * @param foundAt the place of the found word in the whole text. 0 when no word is there
     */
    private static String toFound(String text, int foundAt) {
        if (foundAt == 0) {
            return null;
        }

        boolean isTheStart = foundAt <= BEFORE_THE_WORD + 1;

        return isTheStart ? text : "…" + CUT_WORD.matcher(text).replaceFirst("");
    }
}
