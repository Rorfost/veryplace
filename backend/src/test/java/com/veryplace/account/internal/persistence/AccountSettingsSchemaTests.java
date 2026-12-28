package com.veryplace.account.internal.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.TestcontainersConfiguration;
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
class AccountSettingsSchemaTests {

    @Autowired
    JdbcClient jdbc;

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"light", "dark"})
    void acceptsAThemeOrNoChoice(String theme) {
        var accountId = createAccount();

        insert(accountId, theme);

        assertThat(rowsOf(accountId)).isOne();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "DARK", "system"})
    void refusesAnyOtherTheme(String theme) {
        var accountId = createAccount();

        assertThatThrownBy(() -> insert(accountId, theme)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void keepsOneRowForEachAccount() {
        var accountId = createAccount();
        insert(accountId, "light");

        assertThatThrownBy(() -> insert(accountId, "dark")).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void needsAnAccount() {
        assertThatThrownBy(() -> insert(UUID.randomUUID(), "dark")).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void goesAwayWithTheAccount() {
        var accountId = createAccount();
        insert(accountId, "dark");

        jdbc.sql("DELETE FROM accounts WHERE id = ?").param(accountId).update();

        assertThat(rowsOf(accountId)).isZero();
    }

    private UUID createAccount() {
        return jdbc.sql("INSERT INTO accounts (email, name) VALUES (?, 'Asha') RETURNING id")
                .param(UUID.randomUUID() + "@example.com")
                .query(UUID.class)
                .single();
    }

    private void insert(UUID accountId, String theme) {
        jdbc.sql("INSERT INTO account_settings (account_id, theme) VALUES (?, ?)")
                .params(accountId, theme)
                .update();
    }

    private int rowsOf(UUID accountId) {
        return jdbc.sql("SELECT count(*) FROM account_settings WHERE account_id = ?")
                .param(accountId)
                .query(Integer.class)
                .single();
    }
}
