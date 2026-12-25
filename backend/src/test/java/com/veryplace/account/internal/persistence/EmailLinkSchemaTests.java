package com.veryplace.account.internal.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.TestcontainersConfiguration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.Parameter;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.CsvSource;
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
@ParameterizedClass
@CsvSource({
    "email_verifications,",
    "password_resets,",
    "email_changes, new_email",
    "email_undos, old_email",
    "account_restores,"
})
class EmailLinkSchemaTests {

    @Parameter(0)
    String table;

    /** Some links also hold an email address. */
    @Parameter(1)
    String emailColumn;

    @Autowired
    JdbcClient jdbc;

    @Test
    void allowsOneLinkPerAccount() {
        var account = insertAccount("raj@example.com");
        insert(account, new byte[32], "1 day");

        assertThatThrownBy(() -> insert(account, hashOf(1), "1 day")).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void refusesTheSameHashTwice() {
        insert(insertAccount("raj@example.com"), hashOf(1), "1 day");
        var other = insertAccount("other@example.com");

        assertThatThrownBy(() -> insert(other, hashOf(1), "1 day")).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void refusesAnUnknownAccount() {
        assertThatThrownBy(() -> insert(UUID.randomUUID(), hashOf(1), "1 day"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // For example, when the code itself is saved by mistake.
    @Test
    void refusesAHashWithTheWrongLength() {
        var account = insertAccount("raj@example.com");

        assertThatThrownBy(() -> insert(account, new byte[43], "1 day"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void refusesALinkThatEndsBeforeItStarts() {
        var account = insertAccount("raj@example.com");

        assertThatThrownBy(() -> insert(account, hashOf(1), "-1 day"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void removesTheLinkTogetherWithTheAccount() {
        var account = insertAccount("raj@example.com");
        insert(account, hashOf(1), "1 day");

        jdbc.sql("DELETE FROM accounts WHERE id = ?").param(account).update();

        assertThat(jdbc.sql("SELECT count(*) FROM " + table + " WHERE account_id = ?")
                        .param(account)
                        .query(Integer.class)
                        .single())
                .isZero();
    }

    private UUID insertAccount(String email) {
        return jdbc.sql("INSERT INTO accounts (email, name) VALUES (?, 'Raj') RETURNING id")
                .param(email)
                .query(UUID.class)
                .single();
    }

    private void insert(UUID accountId, byte[] tokenHash, String lifetime) {
        var column = emailColumn == null ? "" : ", " + emailColumn;
        var value = emailColumn == null ? "" : ", 'someone@example.com'";

        jdbc.sql("""
                        INSERT INTO %s (account_id, token_hash, created_at, expires_at%s)
                        VALUES (?, ?, now(), now() + CAST(? AS interval)%s)
                        """.formatted(table, column, value))
                .params(accountId, tokenHash, lifetime)
                .update();
    }

    private static byte[] hashOf(int number) {
        var hash = new byte[32];
        hash[0] = (byte) number;

        return hash;
    }
}
