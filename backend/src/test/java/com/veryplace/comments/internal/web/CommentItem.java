package com.veryplace.comments.internal.web;

import com.veryplace.collections.TestCollections;
import com.veryplace.ownership.PrivateItem;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.simple.JdbcClient;

/** A comment of the owner about the own collection. */
@TestComponent
public class CommentItem implements PrivateItem {

    private static final String ADDRESS = "/api/v1/collection-comments/";

    private final JdbcClient jdbc;

    CommentItem(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String address() {
        return ADDRESS + "{commentId}";
    }

    @Override
    public String create(UUID ownerId) {
        return ADDRESS
                + jdbc.sql("""
                                INSERT INTO collection_comments (collection_id, account_id, text)
                                VALUES (?, ?, 'Nice') RETURNING id
                                """)
                        .params(TestCollections.insert(jdbc, ownerId), ownerId)
                        .query(UUID.class)
                        .single();
    }

    @Override
    public Optional<String> findSaved(String address) {
        return jdbc.sql("SELECT CAST(count(*) AS TEXT) FROM collection_comments WHERE id = ?")
                .param(UUID.fromString(address.substring(ADDRESS.length())))
                .query(String.class)
                .optional();
    }
}
