package com.veryplace.files.internal.persistence;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The keys of visitors who may download a shared file for some minutes. */
@Repository
@RequiredArgsConstructor
public class DownloadKeys {

    private final JdbcClient jdbc;

    public void save(byte[] keyHash, UUID sharedItemId, Instant expiresAt) {
        jdbc.sql("INSERT INTO shared_file_downloads (key_hash, shared_item_id, expires_at) VALUES (?, ?, ?)")
                .params(keyHash, sharedItemId, inDatabase(expiresAt))
                .update();
    }

    /** Empty when the key is wrong or too old. */
    public Optional<UUID> findSharedItemId(byte[] keyHash, Instant now) {
        return jdbc.sql("SELECT shared_item_id FROM shared_file_downloads WHERE key_hash = ? AND expires_at > ?")
                .params(keyHash, inDatabase(now))
                .query(UUID.class)
                .optional();
    }

    public void deleteExpired(Instant now) {
        jdbc.sql("DELETE FROM shared_file_downloads WHERE expires_at <= ?")
                .param(inDatabase(now))
                .update();
    }

    /** PostgreSQL does not know the type Instant. */
    private static OffsetDateTime inDatabase(Instant time) {
        return time.atOffset(ZoneOffset.UTC);
    }
}
