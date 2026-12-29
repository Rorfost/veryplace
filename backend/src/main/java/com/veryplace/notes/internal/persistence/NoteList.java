package com.veryplace.notes.internal.persistence;

import com.veryplace.collections.ThingKind;
import com.veryplace.collections.ThingsInCollections;
import com.veryplace.search.FoundText;
import com.veryplace.search.SearchWords;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

/** The notes of one user in a list. The database sends only a part of each text, because 20 long ones are slow. */
@Repository
@RequiredArgsConstructor
public class NoteList {

    static final int PREVIEW_LENGTH = 200;

    /** What both lists need from a note, and which notes they show. */
    private static final String COLUMNS = """
            id, title, left(text, :previewLength) AS preview, pinned, created_at, changed_at,
            ARRAY(SELECT tag_id FROM note_tags WHERE note_id = notes.id) AS tag_ids
            """;

    private static final String IS_WANTED = """
            account_id = :accountId AND deleted_at IS NULL
            AND (CAST(:onlyIds AS UUID[]) IS NULL OR id = ANY(:onlyIds))
            AND (CAST(:tagId AS UUID) IS NULL OR EXISTS (
                SELECT 1 FROM note_tags WHERE note_id = notes.id AND tag_id = :tagId))
            """;

    private final JdbcClient jdbc;
    private final ThingsInCollections collections;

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
                .param("titleQuery", words.toNameQuery())
                .param("pattern", words.toPattern())
                .param("beforeTheWord", FoundText.BEFORE_THE_WORD)
                .query(NoteList::toPreview)
                .list();
    }

    private JdbcClient.StatementSpec start(String sql, UUID accountId, NoteFilter filter, UUID cursor, int max) {
        return jdbc.sql(sql)
                .param("previewLength", PREVIEW_LENGTH)
                .param("accountId", accountId)
                .param("onlyIds", idsIn(accountId, filter.collectionId()))
                .param("tagId", filter.tagId())
                .param("cursor", cursor)
                .param("max", max);
    }

    /** @return {@code null} when the collection does not matter */
    private SqlArrayValue idsIn(UUID accountId, UUID collectionId) {
        return collectionId == null
                ? null
                : new SqlArrayValue(
                        "uuid",
                        collections
                                .findThings(accountId, collectionId, ThingKind.NOTE)
                                .toArray());
    }

    private static NotePreview toPreview(ResultSet row, int number) throws SQLException {
        return new NotePreview(
                row.getObject("id", UUID.class),
                row.getString("title"),
                row.getString("preview"),
                FoundText.of(row.getString("found"), row.getInt("found_at")),
                List.of((UUID[]) row.getArray("tag_ids").getArray()),
                row.getBoolean("pinned"),
                row.getTimestamp("created_at").toInstant(),
                row.getTimestamp("changed_at").toInstant());
    }
}
