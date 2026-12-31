package com.veryplace.account.internal.persistence;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.AppTest;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@AppTest
@Transactional
class AccountSchemaTests {

    @Autowired
    JdbcClient jdbc;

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

    private UUID insert(String email, String name) {
        return jdbc.sql("INSERT INTO accounts (email, name) VALUES (?, ?) RETURNING id")
                .params(email, name)
                .query(UUID.class)
                .single();
    }
}
