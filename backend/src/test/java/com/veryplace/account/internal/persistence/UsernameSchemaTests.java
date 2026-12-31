package com.veryplace.account.internal.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.AppTest;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@AppTest
@Transactional
class UsernameSchemaTests {

    private static final OffsetDateTime CURRENT = null;
    private static final OffsetDateTime YESTERDAY = OffsetDateTime.now().minusDays(1);

    @Autowired
    JdbcClient jdbc;

    @Test
    void refusesTheUsernameOfSomeoneElse() {
        insert("raj_patel", createAccount(), CURRENT);
        var otherId = createAccount();

        assertThatThrownBy(() -> insert("raj_patel", otherId, CURRENT)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void refusesAnOldUsernameOfSomeoneElse() {
        insert("raj_patel", createAccount(), YESTERDAY);
        var otherId = createAccount();

        assertThatThrownBy(() -> insert("raj_patel", otherId, CURRENT)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void refusesASecondCurrentUsername() {
        var accountId = createAccount();
        insert("raj_old", accountId, YESTERDAY);
        insert("raj_new", accountId, CURRENT);

        assertThatThrownBy(() -> insert("raj_other", accountId, CURRENT)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void removesTheUsernamesTogetherWithTheAccount() {
        var accountId = createAccount();
        insert("raj_old", accountId, YESTERDAY);
        insert("raj_new", accountId, CURRENT);

        jdbc.sql("DELETE FROM accounts WHERE id = ?").param(accountId).update();

        assertThat(usernamesOf(accountId)).isEmpty();
    }

    private UUID createAccount() {
        return jdbc.sql("INSERT INTO accounts (email, name) VALUES (?, 'Raj') RETURNING id")
                .param(UUID.randomUUID() + "@example.com")
                .query(UUID.class)
                .single();
    }

    private void insert(String username, UUID accountId, OffsetDateTime replacedAt) {
        jdbc.sql("INSERT INTO usernames (username, account_id, replaced_at) VALUES (?, ?, ?)")
                .params(username, accountId, replacedAt)
                .update();
    }

    private List<String> usernamesOf(UUID accountId) {
        return jdbc.sql("SELECT username FROM usernames WHERE account_id = ?")
                .param(accountId)
                .query(String.class)
                .list();
    }
}
