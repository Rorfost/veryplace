package com.veryplace.bookmarks.internal.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.TestcontainersConfiguration;
import jakarta.persistence.EntityManager;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class BookmarkSchemaTests {

    private static final UUID OWNER = UUID.randomUUID();

    @Autowired
    JdbcClient jdbc;

    @Autowired
    BookmarkRepository bookmarks;

    @Autowired
    EntityManager entities;

    // What the database accepts

    /** An emoji counts as one character here, and as two in Java. */
    @Test
    void acceptsTheLongestBookmark() {
        String longest = newUrl() + "/";

        assertThat(insert(Map.of(
                        "url", longest + "a".repeat(2048 - longest.length()),
                        "title", "🌴".repeat(200),
                        "description", "🌴".repeat(1000))))
                .isNotNull();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"javascript:alert(1)", "data:text/html,hi", "ftp://a.example", "example.com", "https://a b"})
    void refusesAnythingThatIsNoWebsite(String url) {
        assertRefused(Map.of("url", url));
    }

    @Test
    void refusesAnAddressThatIsTooLong() {
        assertRefused(Map.of("url", "https://a.example/" + "a".repeat(2031)));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 201})
    void refusesATitleThatIsEmptyOrTooLong(int length) {
        assertRefused(Map.of("title", "a".repeat(length)));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1001})
    void refusesADescriptionThatIsEmptyOrTooLong(int length) {
        assertRefused(Map.of("description", "a".repeat(length)));
    }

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

    @Test
    void readsABookmark() {
        String url = newUrl();
        BookmarkEntity bookmark = bookmarks
                .findById(insert(Map.of("url", url, "title", "Trains", "description", "For the trip")))
                .orElseThrow();

        assertThat(bookmark.getAccountId()).isEqualTo(OWNER);
        assertThat(bookmark.getUrl()).isEqualTo(url);
        assertThat(bookmark.getTitle()).isEqualTo("Trains");
        assertThat(bookmark.getDescription()).isEqualTo("For the trip");
        assertThat(bookmark.getCreatedAt()).isNotNull();
    }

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
