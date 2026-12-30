package com.veryplace.sharing.internal.persistence;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The keys of visitors who opened something with many parts. */
@Repository
@RequiredArgsConstructor
public class VisitRepository {

    private final JdbcClient jdbc;

    public void save(byte[] keyHash, byte[] pictureKeyHash, UUID itemId, Instant expiresAt) {
        jdbc.sql(
                        "INSERT INTO shared_visits (key_hash, picture_key_hash, shared_item_id, expires_at) VALUES (?, ?, ?, ?)")
                .params(keyHash, pictureKeyHash, itemId, expiresAt.atOffset(ZoneOffset.UTC))
                .update();
    }

    /** Empty when the key is wrong or too old. */
    public Optional<UUID> findItemId(byte[] keyHash, Instant now) {
        return jdbc.sql("SELECT shared_item_id FROM shared_visits WHERE key_hash = ? AND expires_at > ?")
                .params(keyHash, now.atOffset(ZoneOffset.UTC))
                .query(UUID.class)
                .optional();
    }

    /** From now on, everyone must open the item again. */
    public void deleteVisitsOf(UUID itemId) {
        jdbc.sql("DELETE FROM shared_visits WHERE shared_item_id = ?")
                .param(itemId)
                .update();
    }

    /** The same with the key that opens only the pictures. */
    public Optional<UUID> findItemIdForPictures(byte[] pictureKeyHash, Instant now) {
        return jdbc.sql("SELECT shared_item_id FROM shared_visits WHERE picture_key_hash = ? AND expires_at > ?")
                .params(pictureKeyHash, now.atOffset(ZoneOffset.UTC))
                .query(UUID.class)
                .optional();
    }

    public void deleteExpired(Instant now) {
        jdbc.sql("DELETE FROM shared_visits WHERE expires_at <= ?")
                .param(now.atOffset(ZoneOffset.UTC))
                .update();
    }
}
