package com.veryplace.sharing.internal.texts;

import com.veryplace.search.SearchKind;
import com.veryplace.search.TableSearch;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Shared texts for the search. Without a title, a text shows its first words. */
@Component
class TextSearch extends TableSearch {

    private static final String ITEMS = """
            SELECT id, account_id,
                COALESCE(title, NULLIF(btrim(regexp_replace(left(content, 100), '[[:space:]]+', ' ', 'g')), '')) AS name,
                content AS text, NULL AS url, created_at AS saved_at, search_words AS words
            FROM shared_items JOIN shared_texts ON shared_item_id = id
            """;

    TextSearch(JdbcClient jdbc) {
        super(jdbc, SearchKind.TEXT, ITEMS);
    }
}
