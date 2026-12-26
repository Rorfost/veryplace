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
class SharedSecretSchemaTests {

    private static final String LOCKED = "x".repeat(60);

    @Autowired
    JdbcClient jdbc;

    private UUID item;

    @BeforeEach
    void createItem() {
        item = jdbc.sql("""
                        INSERT INTO shared_items (account_id, kind, code)
                        VALUES (uuidv7(), 'SECRET', 'k7m2xq9rk7m2xq9rk7m2xq') RETURNING id
                        """).query(UUID.class).single();
    }

    @ParameterizedTest
    @CsvSource({"1, 39", "100, 53371"})
    void acceptsTheShortestAndTheLongestSecret(int label, int encryptedText) {
        insert(item, "a".repeat(label), "x".repeat(encryptedText));

        assertThat(countOfSecrets()).isOne();
    }

    @ParameterizedTest
    @CsvSource({"0, 39", "101, 39", "1, 38", "1, 53372"})
    void refusesAWrongLength(int label, int encryptedText) {
        assertThatThrownBy(() -> insert(item, "a".repeat(label), "x".repeat(encryptedText)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void anOpenedSecretMustBeGone() {
        insert(item, null, LOCKED);

        assertThatThrownBy(() -> jdbc.sql("UPDATE shared_secrets SET opened_at = now() WHERE shared_item_id = ?")
                        .param(item)
                        .update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void refusesASecretWithoutASharedItem() {
        assertThatThrownBy(() -> insert(UUID.randomUUID(), null, LOCKED))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void goesAwayWithItsSharedItem() {
        insert(item, null, LOCKED);

        jdbc.sql("DELETE FROM shared_items WHERE id = ?").param(item).update();

        assertThat(countOfSecrets()).isZero();
    }

    private void insert(UUID itemId, String label, String encryptedText) {
        jdbc.sql("INSERT INTO shared_secrets (shared_item_id, label, encrypted_text) VALUES (?, ?, ?)")
                .params(itemId, label, encryptedText)
                .update();
    }

    private long countOfSecrets() {
        return jdbc.sql("SELECT count(*) FROM shared_secrets WHERE shared_item_id = ?")
                .param(item)
                .query(Long.class)
                .single();
    }
}
