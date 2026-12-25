package com.veryplace.sharing.internal.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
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

    public ShortLinkEntity(UUID sharedItemId, String targetUrl) {
        this.sharedItemId = sharedItemId;
        this.targetUrl = targetUrl;
    }

    public void changeTargetUrl(String newTargetUrl) {
        targetUrl = newTargetUrl;
    }
}
