package com.veryplace.account;

import static org.assertj.core.api.Assertions.assertThat;

import com.veryplace.TestcontainersConfiguration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class AccountServiceTests {

    @Autowired
    AccountService accounts;

    @Autowired
    JdbcClient jdbc;

    @Test
    void findsAccountById() {
        var id = insertAccount();
        var signedUpAt = jdbc.sql("SELECT created_at FROM accounts WHERE id = ?")
                .param(id)
                .query(Instant.class)
                .single();

        assertThat(accounts.findById(id)).contains(new Account(id, "raj@example.com", "Raj", signedUpAt));
    }

    @Test
    void findsNothingForUnknownId() {
        assertThat(accounts.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void hidesDeletedAccount() {
        var id = insertAccount();

        jdbc.sql("UPDATE accounts SET deleted_at = now() WHERE id = ?")
                .param(id)
                .update();

        assertThat(accounts.findById(id)).isEmpty();
    }

    @Test
    void findsTheCurrentUsername() {
        var id = insertAccount();
        assertThat(accounts.findUsername(id)).isEmpty();

        jdbc.sql(
                        "INSERT INTO usernames (username, account_id, replaced_at) VALUES ('raj_old', ?, now()), ('raj_new', ?, NULL)")
                .params(id, id)
                .update();

        assertThat(accounts.findUsername(id)).contains("raj_new");
    }

    @Test
    void findsTheOwnerOfTheCurrentAndOfAnOldUsername() {
        var id = insertAccount();

        jdbc.sql(
                        "INSERT INTO usernames (username, account_id, replaced_at) VALUES ('raj_old', ?, now()), ('raj_new', ?, NULL)")
                .params(id, id)
                .update();

        assertThat(accounts.findIdByUsername("raj_new")).contains(id);
        assertThat(accounts.findIdByUsername("raj_old")).contains(id);
        assertThat(accounts.findIdByUsername("someone")).isEmpty();
    }

    private UUID insertAccount() {
        return jdbc.sql("INSERT INTO accounts (email, name) VALUES ('raj@example.com', 'Raj') RETURNING id")
                .query(UUID.class)
                .single();
    }
}
