package com.veryplace.collections.internal.service;

import com.veryplace.search.SearchKind;
import com.veryplace.search.TableSearch;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Collections for the search in everything. A user has only some, so the database needs no saved words for them. */
@Component
class CollectionSearch extends TableSearch {

    private static final String ITEMS = """
            SELECT id, account_id, name, description AS text, NULL AS url, changed_at AS saved_at,
                to_search_words(name, description) AS words
            FROM collections
            WHERE deleted_at IS NULL
            """;

    CollectionSearch(JdbcClient jdbc) {
        super(jdbc, SearchKind.COLLECTION, ITEMS);
    }
}
