package com.veryplace.sharing.internal.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.TestcontainersConfiguration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class ShortLinkSchemaTests {

    private static final String WEBSITE = "https://example.com/";

    @Autowired
    ShortLinkRepository links;

    @Autowired
    JdbcClient jdbc;

    private UUID item;

    @BeforeEach
    void createItem() {
        item = jdbc.sql("""
                        INSERT INTO shared_items (account_id, kind, code)
                        VALUES (uuidv7(), 'LINK', 'k7m2xq9r') RETURNING id
                        """).query(UUID.class).single();
    }

    @Test
    void savesALink() {
        links.saveAndFlush(new ShortLinkEntity(item, WEBSITE, null));

        assertThat(targetsOf(item)).containsExactly(WEBSITE);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "http://example.com",
                "https://example.com:8443/trip?day=2&city=goa#map",
                "https://example.com/a(b)%20c",
                "https://उदाहरण.भारत/यात्रा"
            })
    void acceptsAWebsite(String targetUrl) {
        insert(item, targetUrl);

        assertThat(targetsOf(item)).containsExactly(targetUrl);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(
            strings = {
                "",
                "https://",
                "example.com",
                "//example.com",
                "javascript:alert(1)",
                "ftp://example.com",
                "data:text/html,hello",
                " https://example.com",
                "https://example.com/my trip",
                "https://example.com\n",
                "https://example.com\b",
                "https://example.com/\r\nSet-Cookie:a=b",
                "javascript:alert(1)\nhttps://example.com"
            })
    void refusesEverythingElse(String targetUrl) {
        assertRefused(item, targetUrl);
    }

    @Test
    void acceptsALongAddress() {
        insert(item, WEBSITE + "a".repeat(2048 - WEBSITE.length()));

        assertThat(targetsOf(item)).hasSize(1);
    }

    @Test
    void refusesALongerAddress() {
        assertRefused(item, WEBSITE + "a".repeat(2049 - WEBSITE.length()));
    }

    @Test
    void refusesALinkWithoutASharedItem() {
        assertRefused(UUID.randomUUID(), WEBSITE);
    }

    @Test
    void goesAwayWithItsSharedItem() {
        insert(item, WEBSITE);

        jdbc.sql("DELETE FROM shared_items WHERE id = ?").param(item).update();

        assertThat(targetsOf(item)).isEmpty();
    }

    private void assertRefused(UUID itemId, String targetUrl) {
        assertThatThrownBy(() -> insert(itemId, targetUrl)).isInstanceOf(DataIntegrityViolationException.class);
    }

    private void insert(UUID itemId, String targetUrl) {
        jdbc.sql("INSERT INTO short_links (shared_item_id, target_url) VALUES (?, ?)")
                .params(itemId, targetUrl)
                .update();
    }

    private List<String> targetsOf(UUID itemId) {
        return jdbc.sql("SELECT target_url FROM short_links WHERE shared_item_id = ?")
                .param(itemId)
                .query(String.class)
                .list();
    }
}
