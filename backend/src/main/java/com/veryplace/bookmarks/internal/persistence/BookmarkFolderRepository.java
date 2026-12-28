package com.veryplace.bookmarks.internal.persistence;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface BookmarkFolderRepository extends JpaRepository<BookmarkFolderEntity, UUID> {

    long countByAccountId(UUID accountId);

    Optional<BookmarkFolderEntity> findByIdAndAccountId(UUID id, UUID accountId);

    /** Before a bookmark moves into the folder. Nobody can delete the folder until our transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT f FROM BookmarkFolderEntity f WHERE f.id = :id AND f.accountId = :accountId")
    Optional<BookmarkFolderEntity> findAndLockByIdAndAccountId(UUID id, UUID accountId);

    /**
     * The database takes all bookmarks out of the folder, also the ones in the trash.
     *
     * @return 0 when the user has no such folder
     */
    @Modifying
    @Query("DELETE FROM BookmarkFolderEntity f WHERE f.id = :id AND f.accountId = :accountId")
    int deleteByIdAndAccountId(UUID id, UUID accountId);

    /** From A to Z. */
    @Query("SELECT f FROM BookmarkFolderEntity f WHERE f.accountId = :accountId ORDER BY lower(f.name)")
    List<BookmarkFolderEntity> findAllOf(UUID accountId);
}
