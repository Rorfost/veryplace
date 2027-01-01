package com.veryplace.comments.internal.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CommentRepository {

    private static final String SELECT =
            "SELECT id, collection_id, account_id, text, written_at FROM collection_comments WHERE ";

    private final JdbcClient jdbc;

    public Comment add(UUID collectionId, UUID accountId, String text) {
        return jdbc.sql("""
                        INSERT INTO collection_comments (collection_id, account_id, text) VALUES (?, ?, ?)
                        RETURNING id, collection_id, account_id, text, written_at
                        """)
                .params(collectionId, accountId, text)
                .query(Comment.class)
                .single();
    }

    public Optional<Comment> find(UUID commentId) {
        return jdbc.sql(SELECT + "id = ?").param(commentId).query(Comment.class).optional();
    }

    /**
     * The newest is first.
     *
     * @param before the last comment of the page before. {@code null} for the first page
     */
    public List<Comment> findIn(UUID collectionId, UUID before, int max) {
        return jdbc.sql(SELECT + """
                        collection_id = :collectionId AND (CAST(:before AS UUID) IS NULL OR id < :before)
                        ORDER BY id DESC
                        LIMIT :max
                        """)
                .param("collectionId", collectionId)
                .param("before", before)
                .param("max", max)
                .query(Comment.class)
                .list();
    }

    public List<Comment> findAllOf(UUID accountId) {
        return jdbc.sql(SELECT + "account_id = ? ORDER BY id")
                .param(accountId)
                .query(Comment.class)
                .list();
    }

    public int countIn(UUID collectionId) {
        return jdbc.sql("SELECT count(*) FROM collection_comments WHERE collection_id = ?")
                .param(collectionId)
                .query(Integer.class)
                .single();
    }

    public void delete(UUID commentId) {
        jdbc.sql("DELETE FROM collection_comments WHERE id = ?")
                .param(commentId)
                .update();
    }
}
