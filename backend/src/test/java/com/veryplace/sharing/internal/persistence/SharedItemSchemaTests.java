package com.veryplace.sharing.internal.persistence;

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
class SharedItemSchemaTests {

    private static final UUID OWNER = UUID.randomUUID();
    private static final String CODE = "k7m2xq9r";
    private static final OffsetDateTime TOMORROW = OffsetDateTime.now().plusDays(1);

    @Autowired
    JdbcClient jdbc;

    @Test
    void refusesAnEndDateInThePast() {
        assertRefused(OffsetDateTime.now().minusMinutes(1), null, 0);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void refusesAnItemThatNobodyCouldOpen(int maxOpens) {
        assertRefused(null, maxOpens, 0);
    }

    @Test
    void refusesANegativeCount() {
        assertRefused(null, null, -1);
    }

    @Test
    void refusesAnItemWithoutAnOwner() {
        assertRefused(null, "LINK", CODE);
    }

    @Test
    void refusesAnItemWithoutAKind() {
        assertRefused(OWNER, null, CODE);
    }

    @Test
    void refusesACodeThatIsUsed() {
        insert(OWNER, "LINK", CODE);

        assertThatThrownBy(() -> insert(OWNER, "LINK", CODE)).isInstanceOf(DuplicateKeyException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"k7m2xq9", "K7M2XQ9R", "k7m2xq9a", "k7m2xq9r\n"})
    void refusesAWrongCode(String code) {
        assertRefused(OWNER, "LINK", code);
    }

    @ParameterizedTest
    @ValueSource(strings = {"a", "goa_2026", "a--b"})
    void acceptsAGoodName(String name) {
        insertName(OWNER, "k7m2xq9r", name);
        // Another user can have the same name.
        insertName(UUID.randomUUID(), "k7m2xq9s", name);
    }

    @Test
    void refusesANameThatTheOwnerAlreadyUses() {
        insertName(OWNER, "k7m2xq9r", "my-trip");

        assertThatThrownBy(() -> insertName(OWNER, "k7m2xq9s", "my-trip")).isInstanceOf(DuplicateKeyException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "My-Trip", "-trip", "trip-", "my trip", "यात्रा", "trip\n"})
    void refusesAWrongName(String name) {
        assertThatThrownBy(() -> insertName(OWNER, CODE, name)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void aNameHasAtMost50Characters() {
        insertName(OWNER, "k7m2xq9r", "a".repeat(50));

        assertThatThrownBy(() -> insertName(OWNER, "k7m2xq9s", "a".repeat(51)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void acceptsAnItemOfAGuest() {
        insertGuest("k7m2xq9r", "my-trip");

        assertThatThrownBy(() -> insertGuest("k7m2xq9s", "my-trip")).isInstanceOf(DuplicateKeyException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "My-Trip", "my trip", "k7m2xq9s", "k7m2xq9sk7m2xq9sk7m2xq9sk7m2xq9sk7m2xq9s"})
    void refusesANameOfAGuestThatIsWrongOrLooksLikeACode(String name) {
        assertThatThrownBy(() -> insertGuest(CODE, name)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "expires_at = NULL",
                "guest_key_hash = NULL",
                "account_id = uuidv7()",
                "name = 'my-trip'",
                "password_hash = 'hash'",
                "max_opens = 5"
            })
    void aGuestHasAKeyAndAnEndAndNoOtherRules(String change) {
        insertGuest(CODE, "my-trip");

        assertThatThrownBy(() -> jdbc.sql("UPDATE shared_items SET %s WHERE guest_name = 'my-trip'".formatted(change))
                        .update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"blocked_at = now()", "block_reason = 'SPAM'"})
    void aBlockNeedsATimeAndAReason(String change) {
        var item = insert(null, null, 0);

        assertThatThrownBy(() -> jdbc.sql("UPDATE shared_items SET %s WHERE id = ?".formatted(change))
                        .param(item)
                        .update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void oneThingHasOnlyOneLinkOfItsOwner() {
        UUID note = UUID.randomUUID();
        insertContent(OWNER, CODE, note);

        // The ID of a note can come back at another user, when the first note is gone.
        insertContent(UUID.randomUUID(), CODE.replace('2', '3') + "4", note);

        assertThatThrownBy(() -> insertContent(OWNER, CODE + "5", note))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private void insertContent(UUID accountId, String code, UUID contentId) {
        jdbc.sql("INSERT INTO shared_items (account_id, kind, code, content_id) VALUES (?, 'NOTE', ?, ?)")
                .params(accountId, code, contentId)
                .update();
    }

    private void insertGuest(String code, String name) {
        jdbc.sql("""
                        INSERT INTO shared_items (kind, code, guest_name, guest_key_hash, expires_at)
                        VALUES ('LINK', ?, ?, 'hash', ?)
                        """).params(code, name, TOMORROW).update();
    }

    private void insertName(UUID accountId, String code, String name) {
        jdbc.sql("INSERT INTO shared_items (account_id, kind, code, name) VALUES (?, 'LINK', ?, ?)")
                .params(accountId, code, name)
                .update();
    }

    private void assertRefused(OffsetDateTime expiresAt, Integer maxOpens, long openCount) {
        assertThatThrownBy(() -> insert(expiresAt, maxOpens, openCount))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private void assertRefused(UUID accountId, String kind, String code) {
        assertThatThrownBy(() -> insert(accountId, kind, code)).isInstanceOf(DataIntegrityViolationException.class);
    }

    private UUID insert(OffsetDateTime expiresAt, Integer maxOpens, long openCount) {
        return jdbc.sql("""
                        INSERT INTO shared_items (account_id, kind, code, expires_at, max_opens, open_count)
                        VALUES (?, 'LINK', ?, ?, ?, ?) RETURNING id
                        """)
                .params(OWNER, CODE, expiresAt, maxOpens, openCount)
                .query(UUID.class)
                .single();
    }

    private void insert(UUID accountId, String kind, String code) {
        jdbc.sql("INSERT INTO shared_items (account_id, kind, code) VALUES (?, ?, ?)")
                .params(accountId, kind, code)
                .update();
    }
}
