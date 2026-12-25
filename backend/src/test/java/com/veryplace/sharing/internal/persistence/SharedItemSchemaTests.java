package com.veryplace.sharing.internal.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.veryplace.TestcontainersConfiguration;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class SharedItemSchemaTests {

    private static final UUID OWNER = UUID.randomUUID();
    private static final OffsetDateTime TOMORROW = OffsetDateTime.now().plusDays(1);

    @Autowired
    JdbcClient jdbc;

    @Test
    void acceptsAnItemWithoutRules() {
        var id = insert(OWNER, null, null, 0);

        assertThat(jdbc.sql("SELECT open_count FROM shared_items WHERE id = ?")
                        .param(id)
                        .query(Long.class)
                        .single())
                .isZero();
    }

    @Test
    void acceptsAnItemWithRules() {
        assertThat(insert(OWNER, TOMORROW, 1, 0)).isNotNull();
    }

    @Test
    void refusesAnItemWithoutAnOwner() {
        assertRefused(null, null, null, 0);
    }

    @Test
    void refusesAnEndDateInThePast() {
        assertRefused(OWNER, OffsetDateTime.now().minusMinutes(1), null, 0);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void refusesAnItemThatNobodyCouldOpen(int maxOpens) {
        assertRefused(OWNER, null, maxOpens, 0);
    }

    @Test
    void refusesANegativeCount() {
        assertRefused(OWNER, null, null, -1);
    }

    private void assertRefused(UUID accountId, OffsetDateTime expiresAt, Integer maxOpens, long openCount) {
        assertThatThrownBy(() -> insert(accountId, expiresAt, maxOpens, openCount))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private UUID insert(UUID accountId, OffsetDateTime expiresAt, Integer maxOpens, long openCount) {
        return jdbc.sql("""
                        INSERT INTO shared_items (account_id, expires_at, max_opens, open_count)
                        VALUES (?, ?, ?, ?) RETURNING id
                        """)
                .params(accountId, expiresAt, maxOpens, openCount)
                .query(UUID.class)
                .single();
    }
}
