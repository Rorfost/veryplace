package com.veryplace.account.internal.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.TestcontainersConfiguration;
import java.time.OffsetDateTime;
import java.util.List;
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
class UsernameSchemaTests {

    private static final OffsetDateTime CURRENT = null;
    private static final OffsetDateTime LATER = OffsetDateTime.now().plusDays(30);

    @Autowired
    JdbcClient jdbc;

    @ParameterizedTest
    @ValueSource(strings = {"raj", "raj_patel_07", "a__", "abcdefghijklmnopqrstuvwxyz1234"})
    void acceptsAGoodUsername(String username) {
        var accountId = createAccount();

        insert(username, accountId, CURRENT);

        assertThat(usernamesOf(accountId)).containsExactly(username);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(
            strings = {
                "",
                "ab",
                "abcdefghijklmnopqrstuvwxyz12345",
                "Raj",
                "07raj",
                "_raj",
                "raj patel",
                "raj-patel",
                "raj.patel",
                "राजपटेल",
                "raj\n"
            })
    void refusesAWrongUsername(String username) {
        var accountId = createAccount();

        assertThatThrownBy(() -> insert(username, accountId, CURRENT))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void refusesTheUsernameOfSomeoneElse() {
        insert("raj_patel", createAccount(), CURRENT);
        var otherId = createAccount();

        assertThatThrownBy(() -> insert("raj_patel", otherId, CURRENT)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void refusesTheReservedUsernameOfSomeoneElse() {
        insert("raj_patel", createAccount(), LATER);
        var otherId = createAccount();

        assertThatThrownBy(() -> insert("raj_patel", otherId, CURRENT)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void refusesASecondCurrentUsername() {
        var accountId = createAccount();
        insert("raj_old", accountId, LATER);
        insert("raj_new", accountId, CURRENT);

        assertThatThrownBy(() -> insert("raj_other", accountId, CURRENT)).isInstanceOf(DuplicateKeyException.class);
    }

    // Otherwise one user could reserve many good names.
    @Test
    void refusesASecondOldUsername() {
        var accountId = createAccount();
        insert("raj_old", accountId, LATER);
        insert("raj_new", accountId, CURRENT);

        assertThatThrownBy(() -> insert("raj_older", accountId, LATER.plusDays(1)))
                .isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void refusesAUsernameWithoutAnAccount() {
        assertThatThrownBy(() -> insert("raj_patel", UUID.randomUUID(), CURRENT))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void removesTheUsernamesTogetherWithTheAccount() {
        var accountId = createAccount();
        insert("raj_old", accountId, LATER);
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

    private void insert(String username, UUID accountId, OffsetDateTime reservedUntil) {
        jdbc.sql("INSERT INTO usernames (username, account_id, reserved_until) VALUES (?, ?, ?)")
                .params(username, accountId, reservedUntil)
                .update();
    }

    private List<String> usernamesOf(UUID accountId) {
        return jdbc.sql("SELECT username FROM usernames WHERE account_id = ?")
                .param(accountId)
                .query(String.class)
                .list();
    }
}
