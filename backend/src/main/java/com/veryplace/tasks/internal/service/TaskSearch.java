package com.veryplace.tasks.internal.service;

import com.veryplace.search.SearchKind;
import com.veryplace.search.TableSearch;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Open and done tasks for the search. */
@Component
class TaskSearch extends TableSearch {

    private static final String ITEMS = """
            SELECT id, account_id, title AS name, description AS text, NULL AS url, created_at AS saved_at,
                search_words AS words
            FROM tasks
            WHERE deleted_at IS NULL
            """;

    TaskSearch(JdbcClient jdbc) {
        super(jdbc, SearchKind.TASK, ITEMS);
    }
}
