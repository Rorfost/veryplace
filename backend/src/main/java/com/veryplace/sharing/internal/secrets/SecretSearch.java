package com.veryplace.sharing.internal.secrets;

import com.veryplace.search.SearchKind;
import com.veryplace.search.TableSearch;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Secrets for the search, only by their shared_secrets.label. Nobody but the reader can open the secret itself. */
@Component
class SecretSearch extends TableSearch {

    private static final String ITEMS = """
            SELECT id, account_id, shared_secrets.label AS name, NULL AS text, NULL AS url, created_at AS saved_at,
                to_search_words(shared_secrets.label, NULL) AS words
            FROM shared_items JOIN shared_secrets ON shared_item_id = id
            """;

    SecretSearch(JdbcClient jdbc) {
        super(jdbc, SearchKind.SECRET, ITEMS);
    }
}
