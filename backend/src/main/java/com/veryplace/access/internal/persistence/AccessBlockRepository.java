package com.veryplace.access.internal.persistence;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Who does not want to get anything from whom. */
@Repository
@RequiredArgsConstructor
public class AccessBlockRepository {

    private final JdbcClient jdbc;

    /** Does nothing when the person is blocked already. */
    public void block(UUID accountId, UUID blockedId) {
        jdbc.sql("INSERT INTO access_blocks (account_id, blocked_id) VALUES (?, ?) ON CONFLICT DO NOTHING")
                .params(accountId, blockedId)
                .update();
    }

    /** @return false when the user did not block this person */
    public boolean unblock(UUID accountId, UUID id) {
        return jdbc.sql("DELETE FROM access_blocks WHERE account_id = ? AND id = ?")
                        .params(accountId, id)
                        .update()
                == 1;
    }

    public boolean isBlocked(UUID accountId, UUID blockedId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM access_blocks WHERE account_id = ? AND blocked_id = ?)")
                .params(accountId, blockedId)
                .query(Boolean.class)
                .single();
    }

    /** The newest is first. */
    public List<BlockedPerson> findAll(UUID accountId) {
        return jdbc.sql(
                        "SELECT id, blocked_id FROM access_blocks WHERE account_id = ? ORDER BY blocked_at DESC, id DESC")
                .param(accountId)
                .query(BlockedPerson.class)
                .list();
    }
}
