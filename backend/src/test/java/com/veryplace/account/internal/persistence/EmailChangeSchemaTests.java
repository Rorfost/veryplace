package com.veryplace.account.internal.persistence;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.TestcontainersConfiguration;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

/** The email in these tables goes into "accounts" later, so it needs the same rules. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class EmailChangeSchemaTests {

    @Autowired
    JdbcClient jdbc;

    @ParameterizedTest
    @CsvSource({
        "email_changes, new_email, Raj@example.com",
        "email_changes, new_email, no-at-sign",
        "email_undos, old_email, Raj@example.com",
        "email_undos, old_email, no-at-sign"
    })
    void refusesAnEmailThatAnAccountCannotHave(String table, String column, String email) {
        assertThatThrownBy(() ->
                        jdbc.sql("""
                        WITH account AS (INSERT INTO accounts (email, name) VALUES ('raj@example.com', 'Raj') RETURNING id)
                        INSERT INTO %s (account_id, %s, token_hash, created_at, expires_at)
                        SELECT id, ?, decode(repeat('00', 32), 'hex'), now(), now() + interval '1 day' FROM account
                        """.formatted(table, column)).param(email).update())
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining(column);
    }
}
