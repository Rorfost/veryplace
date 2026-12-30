package com.veryplace.search;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;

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
    public List<FoundItem> find(SearchFilter filter, SearchPosition after, int max) {
        SearchWords words = filter.words();

        String sql = """
                SELECT id, account_id, name, url, saved_at, in_name, found_at,
                    substr(text, greatest(1, found_at - :beforeTheWord), :foundLength) AS found
                FROM (
                    SELECT *
                    FROM (
                        SELECT *, COALESCE(words @@ to_tsquery('simple', :nameQuery), false) AS in_name
                        FROM (%s) AS items
                        WHERE account_id = ANY(:ownerIds)
                    ) AS items
                    WHERE (CAST(:query AS TEXT) IS NULL OR words @@ to_tsquery('simple', :query))
                        AND (CAST(:savedAfter AS TIMESTAMPTZ) IS NULL OR saved_at > :savedAfter)
                        AND (CAST(:itemIds AS UUID[]) IS NULL OR id = ANY(:itemIds))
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
                .param("ownerIds", toArray(filter.ownerIds()))
                .param("savedAfter", toTimestamp(filter.savedAfter()))
                .param("itemIds", toArray(filter.itemIds()))
                .param("query", words == null ? null : words.toQuery())
                .param("nameQuery", words == null ? null : words.toNameQuery())
                .param("pattern", words == null ? null : words.toPattern())
                .param("beforeTheWord", FoundText.BEFORE_THE_WORD)
                .param("foundLength", FOUND_LENGTH)
                .param("afterInName", after == null ? null : after.inName())
                .param("afterTime", after == null ? null : toTimestamp(after.savedAt()))
                .param("afterId", after == null ? null : after.id())
                .param("max", max)
                .query(this::toItem)
                .list();
    }

    /** One parameter with all IDs, because many parameters have a limit. */
    private static SqlArrayValue toArray(Set<UUID> ids) {
        return ids == null ? null : new SqlArrayValue("uuid", ids.toArray());
    }

    private static Timestamp toTimestamp(Instant time) {
        return time == null ? null : Timestamp.from(time);
    }

    private FoundItem toItem(ResultSet row, int number) throws SQLException {
        return new FoundItem(
                kind,
                row.getObject("id", UUID.class),
                row.getObject("account_id", UUID.class),
                row.getString("name"),
                FoundText.of(row.getString("found"), row.getInt("found_at")),
                row.getString("url"),
                row.getTimestamp("saved_at").toInstant(),
                row.getBoolean("in_name"));
    }
}
