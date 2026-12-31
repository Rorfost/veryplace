package com.veryplace.files.internal.persistence;

import com.veryplace.storage.FileKey;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The small copies of pictures. Files with the same content share one. */
@Repository
@RequiredArgsConstructor
public class FilePreviewRepository {

    private static final String COLUMNS = "id, storage_key, size_bytes, is_ready";

    private final JdbcClient jdbc;

    public Optional<FilePreview> find(FileKey contentKey) {
        return jdbc.sql("SELECT %s FROM file_previews WHERE content_key = ?".formatted(COLUMNS))
                .param(contentKey.value())
                .query(FilePreview.class)
                .optional();
    }

    public Optional<FilePreview> findById(UUID id) {
        return jdbc.sql("SELECT %s FROM file_previews WHERE id = ?".formatted(COLUMNS))
                .param(id)
                .query(FilePreview.class)
                .optional();
    }

    /**
     * Before the content goes to the storage.
     *
     * @param storageKey {@code null} when we cannot make one
     * @return false when somebody else is making it already
     */
    public boolean add(FileKey contentKey, FileKey storageKey, long sizeBytes) {
        return jdbc.sql("""
                        INSERT INTO file_previews (content_key, storage_key, size_bytes)
                        VALUES (:contentKey, :storageKey, :sizeBytes)
                        ON CONFLICT DO NOTHING
                        """)
                        .param("contentKey", contentKey.value())
                        .param("storageKey", storageKey == null ? null : storageKey.value(), Types.VARCHAR)
                        .param("sizeBytes", sizeBytes)
                        .update()
                == 1;
    }

    public void markAsReady(FileKey contentKey) {
        jdbc.sql("UPDATE file_previews SET is_ready = TRUE WHERE content_key = ?")
                .param(contentKey.value())
                .update();
    }

    public long countBytes() {
        return jdbc.sql("SELECT COALESCE(SUM(size_bytes), 0) FROM file_previews")
                .query(Long.class)
                .single();
    }

    /**
     * The ones without a file, and the ones that never became ready. The next visitor makes a new one of those.
     *
     * @param startedBefore a younger one can still be on its way
     */
    public List<UUID> findUnused(Instant startedBefore, int max) {
        return jdbc.sql("""
                        SELECT id FROM file_previews p
                        WHERE (p.storage_key IS NOT NULL AND NOT p.is_ready AND p.created_at < :startedBefore)
                            OR NOT EXISTS (SELECT 1 FROM files f WHERE f.storage_key = p.content_key)
                        ORDER BY id LIMIT :max
                        """)
                .param("startedBefore", Timestamp.from(startedBefore))
                .param("max", max)
                .query(UUID.class)
                .list();
    }

    public void delete(UUID id) {
        jdbc.sql("DELETE FROM file_previews WHERE id = ?").param(id).update();
    }
}
