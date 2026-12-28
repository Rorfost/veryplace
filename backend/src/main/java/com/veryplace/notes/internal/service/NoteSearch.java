package com.veryplace.notes.internal.service;

import com.veryplace.search.SearchKind;
import com.veryplace.search.TableSearch;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Notes for the search in everything. The notes page has its own search, see {@code NoteList}. */
@Component
class NoteSearch extends TableSearch {

    private static final String ITEMS = """
            SELECT id, account_id, %s AS name, text, NULL AS url, changed_at AS saved_at, search_words AS words
            FROM notes
            WHERE deleted_at IS NULL
            """.formatted(NoteTrash.NAME);

    NoteSearch(JdbcClient jdbc) {
        super(jdbc, SearchKind.NOTE, ITEMS);
    }
}
