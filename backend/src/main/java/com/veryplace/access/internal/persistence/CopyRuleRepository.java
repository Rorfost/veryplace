package com.veryplace.access.internal.persistence;

import com.veryplace.access.AccessKind;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

/** Has only the things that nobody may copy. See {@link com.veryplace.access.CopyRules}. */
@Repository
@RequiredArgsConstructor
public class CopyRuleRepository {

    private final JdbcClient jdbc;

    public void turnOff(UUID ownerId, AccessKind kind, UUID itemId) {
        jdbc.sql("INSERT INTO access_copies_off (owner_id, kind, item_id) VALUES (?, ?, ?) ON CONFLICT DO NOTHING")
                .params(ownerId, kind.name(), itemId)
                .update();
    }

    public void delete(UUID ownerId, Collection<UUID> itemIds) {
        jdbc.sql("DELETE FROM access_copies_off WHERE owner_id = ? AND item_id = ANY(?)")
                .params(ownerId, new SqlArrayValue("uuid", itemIds.toArray()))
                .update();
    }

    public Set<UUID> findOff(UUID ownerId, Collection<UUID> itemIds) {
        return jdbc.sql("SELECT item_id FROM access_copies_off WHERE owner_id = ? AND item_id = ANY(?)")
                .params(ownerId, new SqlArrayValue("uuid", itemIds.toArray()))
                .query(UUID.class)
                .set();
    }
}
