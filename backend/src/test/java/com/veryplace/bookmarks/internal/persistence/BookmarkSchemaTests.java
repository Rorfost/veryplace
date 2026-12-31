package com.veryplace.bookmarks.internal.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.AppTest;
import jakarta.persistence.EntityManager;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

@AppTest
class BookmarkSchemaTests {

    private static final UUID OWNER = UUID.randomUUID();

    @Autowired
    JdbcClient jdbc;

    @Autowired
    BookmarkRepository bookmarks;

    @Autowired
    EntityManager entities;

    // What the database accepts

    // Every website only once

    @Test
    void hasEachWebsiteOnlyOnceForAUser() {
        String url = newUrl();
        insert(Map.of("url", url));

        assertRefused(Map.of("url", url));
        assertThat(insert(Map.of("url", url, "owner", UUID.randomUUID()))).isNotNull();
    }

    @Test
    void canHaveTheSameWebsiteAgainInTheTrash() {
        String url = newUrl();
        moveToTrash(insert(Map.of("url", url)));
        moveToTrash(insert(Map.of("url", url)));

        assertThat(insert(Map.of("url", url))).isNotNull();
    }

    // What our code finds

    /** Nobody has to remember a condition for this, also not for a search by ID. */
    @Test
    void neverFindsABookmarkInTheTrash() {
        UUID hidden = insert(Map.of());
        moveToTrash(hidden);

        assertThat(bookmarks.findById(hidden)).isEmpty();
        assertThat(bookmarks.existsById(hidden)).isFalse();
        assertThat(bookmarks.findAll()).extracting(BookmarkEntity::getId).doesNotContain(hidden);
        assertThat(entities.createQuery("SELECT b FROM BookmarkEntity b WHERE b.id = :id")
                        .setParameter("id", hidden)
                        .getResultList())
                .isEmpty();
    }

    private void assertRefused(Map<String, Object> values) {
        assertThatThrownBy(() -> insert(values)).isInstanceOf(DataIntegrityViolationException.class);
    }

    private static String newUrl() {
        return "https://" + UUID.randomUUID() + ".example";
    }

    private void moveToTrash(UUID bookmarkId) {
        jdbc.sql("UPDATE bookmarks SET deleted_at = now() WHERE id = ?")
                .param(bookmarkId)
                .update();
    }

    /** Saves a correct bookmark with these other values. */
    private UUID insert(Map<String, Object> others) {
        var values = new HashMap<String, Object>(
                Map.of("owner", OWNER, "url", newUrl(), "title", "A website", "description", "More"));
        values.putAll(others);

        return jdbc.sql("""
                        INSERT INTO bookmarks (account_id, url, title, description)
                        VALUES (:owner, :url, :title, :description) RETURNING id
                        """).params(values).query(UUID.class).single();
    }
}
