package com.veryplace.files.internal.persistence;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.transaction.annotation.Transactional;

/**
 * Finds only complete files that are not in the trash. See {@link FileEntity}.
 *
 * <p>The queries in SQL see all rows.
 */
public interface FileRepository extends JpaRepository<FileEntity, UUID> {

    /** Lets only one transaction at a time add files for this account. The lock ends with the transaction. */
    @NativeQuery("SELECT 1 FROM pg_advisory_xact_lock(hashtextextended('files ' || :accountId, 0))")
    int lockUploadsOf(UUID accountId);

    /**
     * Files in the trash count too, or somebody could upload and delete the whole day. An upload that failed does not
     * count.
     *
     * @param failedBefore an upload without its content that is older than this has failed
     */
    @NativeQuery("""
            SELECT COALESCE(SUM(size_bytes), 0) FROM files
            WHERE account_id = :accountId
                AND created_at > :since
                AND (uploaded_at IS NOT NULL OR created_at > :failedBefore)
            """)
    long countUploadedBytes(UUID accountId, Instant since, Instant failedBefore);

    /** From now on, the owner sees the file. */
    @Modifying
    @Transactional
    @NativeQuery("UPDATE files SET uploaded_at = :now WHERE id = :id")
    void markAsUploaded(UUID id, Instant now);

    /** Only for a file that never arrived. Delete its content first, because only the row knows the key. */
    @Modifying
    @Transactional
    @NativeQuery("DELETE FROM files WHERE id = :id AND uploaded_at IS NULL")
    void deleteUnfinished(UUID id);
}
