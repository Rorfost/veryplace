package com.veryplace.sharing.internal.links;

import com.veryplace.search.SearchKind;
import com.veryplace.search.TableSearch;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Short links for the search. Without a name of its own, a link shows the page that it opens. */
@Component
class LinkSearch extends TableSearch {

    private static final String ITEMS = """
            SELECT id, account_id,
                COALESCE(own_name, regexp_replace(target_url, '^https?://(www[.])?|/$', '', 'g')) AS name,
                CASE WHEN own_name IS NOT NULL THEN target_url END AS text,
                NULL AS url, created_at AS saved_at,
                to_search_words(COALESCE(own_name, target_url), code || ' ' || target_url) AS words
            FROM (
                SELECT id, account_id, COALESCE(name, guest_name) AS own_name, target_url, code, created_at
                FROM shared_items JOIN short_links ON shared_item_id = id
            ) AS links
            """;

    LinkSearch(JdbcClient jdbc) {
        super(jdbc, SearchKind.LINK, ITEMS);
    }
}
