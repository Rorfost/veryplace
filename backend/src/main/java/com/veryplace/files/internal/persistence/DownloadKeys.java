package com.veryplace.files.internal.persistence;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The keys of visitors who may download a shared file for some minutes. */
@Repository
@RequiredArgsConstructor
public class DownloadKeys {

    private final JdbcClient jdbc;

    public void save(byte[] keyHash, AllowedDownload download, Instant expiresAt) {
        jdbc.sql("""
                        INSERT INTO shared_file_downloads (key_hash, shared_item_id, collection_id, file_id, expires_at)
                        VALUES (:keyHash, :sharedItemId, CAST(:collectionId AS UUID), CAST(:fileId AS UUID), :expiresAt)
                        """)
                .param("keyHash", keyHash)
                .param("sharedItemId", download.sharedItemId())
                .param("collectionId", download.collectionId())
                .param("fileId", download.fileId())
                .param("expiresAt", inDatabase(expiresAt))
                .update();
    }

    /** Empty when the key is wrong or too old. */
    public Optional<AllowedDownload> find(byte[] keyHash, Instant now) {
        return jdbc.sql("""
                        SELECT shared_item_id, collection_id, file_id FROM shared_file_downloads
                        WHERE key_hash = ? AND expires_at > ?
                        """)
                .params(keyHash, inDatabase(now))
                .query(AllowedDownload.class)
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
