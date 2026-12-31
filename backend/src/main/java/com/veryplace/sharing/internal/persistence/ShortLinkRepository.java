package com.veryplace.sharing.internal.persistence;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ShortLinkRepository extends JpaRepository<ShortLinkEntity, UUID> {

    /**
     * Searches the links of one user. The newest is first.
     *
     * @param search a part of the address, the name or the code, in small letters. An empty text finds everything
     * @param targetUrl the whole address behind the link. {@code null} finds all
     * @param working {@code true} finds the links that people can open now, {@code false} the others. The list can have
     *     both
     * @param before finds only links that are older than this one
     */
    @Query("""
            SELECT l FROM ShortLinkEntity l JOIN SharedItemEntity i ON i.id = l.sharedItemId
            WHERE i.accountId = :accountId
                AND i.id < :before
                AND (:targetUrl IS NULL OR l.targetUrl = :targetUrl)
                AND (LOCATE(:search, LOWER(l.targetUrl)) > 0
                    OR LOCATE(:search, i.name) > 0
                    OR LOCATE(:search, i.guestName) > 0
                    OR LOCATE(:search, i.code) > 0)
                AND CASE
                    WHEN i.blockedAt IS NULL
                        AND i.turnedOffAt IS NULL
                        AND (i.expiresAt IS NULL OR i.expiresAt > :now)
                        AND (i.maxOpens IS NULL OR i.openCount < i.maxOpens)
                    THEN TRUE
                    ELSE FALSE END IN :working
            ORDER BY i.id DESC
            """)
    List<ShortLinkEntity> search(
            UUID accountId,
            String search,
            String targetUrl,
            Collection<Boolean> working,
            UUID before,
            Instant now,
            Limit limit);

    /**
     * Starts a new check of the website when the last answer is too old. Returns 0 when it is not, or when somebody else
     * started a moment ago.
     */
    @Modifying
    @Query("""
            UPDATE ShortLinkEntity l SET l.checkAgainAt = :nextTry
            WHERE l.sharedItemId = :id AND (l.checkAgainAt IS NULL OR l.checkAgainAt <= :now)
            """)
    int startCheck(UUID id, Instant now, Instant nextTry);

    /** Returns 0 when the link opens another address by now. */
    @Modifying
    @Query("""
            UPDATE ShortLinkEntity l SET l.checkAgainAt = :checkAgainAt
            WHERE l.sharedItemId = :id AND l.targetUrl = :checkedUrl
            """)
    int finishCheck(UUID id, String checkedUrl, Instant checkAgainAt);
}
