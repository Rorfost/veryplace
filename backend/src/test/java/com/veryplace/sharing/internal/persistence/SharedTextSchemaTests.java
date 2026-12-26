package com.veryplace.sharing.internal.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.TestcontainersConfiguration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class SharedTextSchemaTests {

    @Autowired
    JdbcClient jdbc;

    private UUID item;

    @BeforeEach
    void createItem() {
        item = jdbc.sql("""
                        INSERT INTO shared_items (account_id, kind, code)
                        VALUES (uuidv7(), 'TEXT', 'k7m2xq9rk7m2xq9rk7m2xq') RETURNING id
                        """).query(UUID.class).single();
    }

    /** An emoji counts as one character here, and as two in Java. */
    @ParameterizedTest
    @CsvSource({"title, 100", "content, 100000"})
    void acceptsTheLongestText(String column, int length) {
        insert(item, column, "🌴".repeat(length));

        assertThat(countOfTexts()).isOne();
    }

    @ParameterizedTest
    @CsvSource({"title, 101", "title, 0", "content, 100001", "content, 0"})
    void refusesATextThatIsTooLongOrEmpty(String column, int length) {
        assertThatThrownBy(() -> insert(item, column, "a".repeat(length)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void refusesATextWithoutASharedItem() {
        assertThatThrownBy(() -> insert(UUID.randomUUID(), "title", "Goa"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void goesAwayWithItsSharedItem() {
        insert(item, "title", "Goa");

        jdbc.sql("DELETE FROM shared_items WHERE id = ?").param(item).update();

        assertThat(countOfTexts()).isZero();
    }

    private void insert(UUID itemId, String column, String value) {
        var title = column.equals("title") ? value : null;
        var content = column.equals("content") ? value : "Meet at 9";

        jdbc.sql("INSERT INTO shared_texts (shared_item_id, title, content, format) VALUES (?, ?, ?, 'PLAIN')")
                .params(itemId, title, content)
                .update();
    }

    private long countOfTexts() {
        return jdbc.sql("SELECT count(*) FROM shared_texts WHERE shared_item_id = ?")
                .param(item)
                .query(Long.class)
                .single();
    }
}
