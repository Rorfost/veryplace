package com.veryplace.sharing.internal.persistence;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface SharedSecretRepository extends JpaRepository<SharedSecretEntity, UUID> {

    @Query("""
            SELECT new com.veryplace.sharing.internal.persistence.SecretInfo(s.sharedItemId, s.label, s.openedAt)
            FROM SharedSecretEntity s WHERE s.sharedItemId IN :ids
            """)
    List<SecretInfo> findInfos(Collection<UUID> ids);

    /** Deletes the content of secrets that nobody can open anymore. The owner still sees that they existed. */
    @Modifying
    @Query("""
            UPDATE SharedSecretEntity s SET s.encryptedText = NULL
            WHERE s.encryptedText IS NOT NULL
                AND s.sharedItemId IN (SELECT i.id FROM SharedItemEntity i WHERE i.expiresAt <= :now)
            """)
    int emptyExpired(Instant now);
}
