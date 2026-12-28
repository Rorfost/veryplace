package com.veryplace.search;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * The search of a module that keeps its items in the database. So the rules about the owner, the words and the order are
 * only here.
 */
@RequiredArgsConstructor
public abstract class TableSearch implements Search {

    /** Enough for the two lines that the page shows. */
    private static final int FOUND_LENGTH = 200;

    private final JdbcClient jdbc;
    private final SearchKind kind;

    /**
     * All items that the search may find, in SQL, without the ones in the trash. The columns are {@code id},
     * {@code account_id}, {@code name}, {@code text}, {@code url}, {@code saved_at} and {@code words}. The function
     * {@code to_search_words} of the database makes the words.
     */
    private final String items;

    @Override
    public SearchKind kind() {
        return kind;
    }

    /** Looks for the place of the words only in the items of this page, because this takes time in a long text. */
    @Override
    public List<FoundItem> find(UUID accountId, SearchWords words, SearchPosition after, int max) {
        String sql = """
                SELECT id, name, url, saved_at, in_name, found_at,
                    substr(text, greatest(1, found_at - :beforeTheWord), :foundLength) AS found
                FROM (
                    SELECT *
                    FROM (
                        SELECT *, words @@ to_tsquery('simple', :nameQuery) AS in_name
                        FROM (%s) AS items
                        WHERE account_id = :accountId
                    ) AS items
                    WHERE words @@ to_tsquery('simple', :query)
                        AND (CAST(:afterId AS UUID) IS NULL OR (in_name, saved_at, id) < (
                            CAST(:afterInName AS BOOLEAN),
                            CAST(:afterTime AS TIMESTAMPTZ),
                            CAST(:afterId AS UUID)))
                    ORDER BY in_name DESC, saved_at DESC, id DESC
                    LIMIT :max
                ) AS items
                CROSS JOIN LATERAL regexp_instr(COALESCE(text, ''), :pattern, 1, 1, 0, 'i') AS found_at
                ORDER BY in_name DESC, saved_at DESC, id DESC
                """.formatted(items);

        return jdbc.sql(sql)
                .param("accountId", accountId)
                .param("query", words.toQuery())
                .param("nameQuery", words.toNameQuery())
                .param("pattern", words.toPattern())
                .param("beforeTheWord", FoundText.BEFORE_THE_WORD)
                .param("foundLength", FOUND_LENGTH)
                .param("afterInName", after == null ? null : after.inName())
                .param("afterTime", after == null ? null : Timestamp.from(after.savedAt()))
                .param("afterId", after == null ? null : after.id())
                .param("max", max)
                .query(this::toItem)
                .list();
    }

    private FoundItem toItem(ResultSet row, int number) throws SQLException {
        return new FoundItem(
                kind,
                row.getObject("id", UUID.class),
                row.getString("name"),
                FoundText.of(row.getString("found"), row.getInt("found_at")),
                row.getString("url"),
                row.getTimestamp("saved_at").toInstant(),
                row.getBoolean("in_name"));
    }
}
