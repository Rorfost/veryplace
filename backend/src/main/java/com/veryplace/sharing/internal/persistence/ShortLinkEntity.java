package com.veryplace.sharing.internal.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** The page behind one short link. Its rules are in {@link SharedItemEntity}. */
@Entity
@Table(name = "short_links")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShortLinkEntity {

    @Id
    private UUID sharedItemId;

    @Column(nullable = false)
    private String targetUrl;

    /** When to ask again if the website is dangerous. Empty when we never got an answer. */
    private Instant checkAgainAt;

    public ShortLinkEntity(UUID sharedItemId, String targetUrl, Instant checkAgainAt) {
        this.sharedItemId = sharedItemId;
        this.targetUrl = targetUrl;
        this.checkAgainAt = checkAgainAt;
    }

    public void changeTargetUrl(String newTargetUrl, Instant newCheckAgainAt) {
        targetUrl = newTargetUrl;
        checkAgainAt = newCheckAgainAt;
    }
}
