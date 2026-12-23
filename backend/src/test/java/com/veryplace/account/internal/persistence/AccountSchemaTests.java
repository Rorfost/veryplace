package com.veryplace.account.internal.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.TestcontainersConfiguration;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class AccountSchemaTests {

    @Autowired
    JdbcClient jdbc;

    @Test
    void fillsInIdAndTimes() {
        var id = insert("raj@example.com", "Raj");

        assertThat(id.version()).isEqualTo(7);

        var row = jdbc.sql("SELECT * FROM accounts WHERE id = ?")
                .param(id)
                .query()
                .singleRow();

        assertThat(row.get("created_at")).isNotNull().isEqualTo(row.get("updated_at"));
        assertThat(row).containsEntry("email_verified_at", null).containsEntry("deleted_at", null);
    }

    @Test
    void allowsAccountWithoutPassword() {
        var id = insert("google-user@example.com", "Google User");

        var row = jdbc.sql("SELECT * FROM accounts WHERE id = ?")
                .param(id)
                .query()
                .singleRow();

        assertThat(row).containsEntry("password_hash", null);
    }

    @Test
    void refusesSameEmailTwice() {
        insert("raj@example.com", "Raj");

        assertThatThrownBy(() -> insert("raj@example.com", "Someone else")).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void keepsEmailReservedWhileDeletedAccountCanBeRestored() {
        var id = insert("raj@example.com", "Raj");

        jdbc.sql("UPDATE accounts SET deleted_at = ? WHERE id = ?")
                .params(OffsetDateTime.now(), id)
                .update();

        assertThatThrownBy(() -> insert("raj@example.com", "Raj")).isInstanceOf(DuplicateKeyException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "Raj@example.com", "no-at-sign", "two words@example.com"})
    void refusesBadEmail(String email) {
        assertThatThrownBy(() -> insert(email, "Raj")).isInstanceOf(DataIntegrityViolationException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void refusesEmptyName(String name) {
        assertThatThrownBy(() -> insert("raj@example.com", name)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void acceptsLongestEmailAndName() {
        // Hindi letters use more bytes, but each one still counts as one character.
        insert("a".repeat(242) + "@example.com", "न".repeat(100));
    }

    @Test
    void refusesTooLongEmail() {
        assertThatThrownBy(() -> insert("a".repeat(243) + "@example.com", "Raj"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void refusesTooLongName() {
        assertThatThrownBy(() -> insert("raj@example.com", "a".repeat(101)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private UUID insert(String email, String name) {
        return jdbc.sql("INSERT INTO accounts (email, name) VALUES (?, ?) RETURNING id")
                .params(email, name)
                .query(UUID.class)
                .single();
    }
}
