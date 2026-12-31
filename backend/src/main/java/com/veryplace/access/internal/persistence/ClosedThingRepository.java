package com.veryplace.access.internal.persistence;

import com.veryplace.access.AccessKind;
import com.veryplace.access.ClosedThings;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
class ClosedThingRepository implements ClosedThings {

    private final JdbcClient jdbc;

    @Override
    @Transactional
    public void close(UUID ownerId, AccessKind kind, UUID itemId, boolean hadLink) {
        jdbc.sql(
                        "INSERT INTO access_closed (owner_id, kind, item_id, had_link) VALUES (?, ?, ?, ?) ON CONFLICT DO NOTHING")
                .params(ownerId, kind.name(), itemId, hadLink)
                .update();
    }

    @Override
    @Transactional
    public boolean open(UUID ownerId, AccessKind kind, UUID itemId) {
        return jdbc.sql("DELETE FROM access_closed WHERE owner_id = ? AND kind = ? AND item_id = ? RETURNING had_link")
                .params(ownerId, kind.name(), itemId)
                .query(Boolean.class)
                .optional()
                .orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> find(UUID ownerId, AccessKind kind) {
        return jdbc.sql("SELECT item_id FROM access_closed WHERE owner_id = ? AND kind = ?")
                .params(ownerId, kind.name())
                .query(UUID.class)
                .set();
    }
}
