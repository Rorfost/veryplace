package com.veryplace.files.internal.service;

import com.veryplace.search.SearchKind;
import com.veryplace.search.TableSearch;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Files for the search, only by their name. */
@Component
class FileSearch extends TableSearch {

    private static final String ITEMS = """
            SELECT id, account_id, name, NULL AS text, NULL AS url, uploaded_at AS saved_at,
                to_search_words(name, NULL) AS words
            FROM files
            WHERE uploaded_at IS NOT NULL AND deleted_at IS NULL AND NOT is_waiting AND NOT is_part
            """;

    FileSearch(JdbcClient jdbc) {
        super(jdbc, SearchKind.FILE, ITEMS);
    }
}
