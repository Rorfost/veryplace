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
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.UuidGenerator;

/**
 * The rules of one shared item, and how often it was opened.
 *
 * <p>Saves only the columns that changed. Without this, turning an item off could overwrite an open that was counted a
 * moment before.
 */
@Entity
@DynamicUpdate
@Table(name = "shared_items")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SharedItemEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID accountId;

    /** Empty when the item has no end date. */
    private Instant expiresAt;

    /** Empty when the item has no password. */
    private String passwordHash;

    /** Empty when there is no limit. */
    private Integer maxOpens;

    /** Only {@link SharedItemRepository#countOpen} changes it. */
    @Column(nullable = false)
    private long openCount;

    private Instant turnedOffAt;

    @Column(nullable = false)
    private Instant createdAt;

    public SharedItemEntity(UUID accountId, Instant expiresAt, String passwordHash, Integer maxOpens) {
        this.accountId = accountId;
        this.expiresAt = expiresAt;
        this.passwordHash = passwordHash;
        this.maxOpens = maxOpens;
        this.createdAt = Instant.now();
    }

    public boolean isTurnedOff() {
        return turnedOffAt != null;
    }

    public boolean isExpired() {
        return expiresAt != null && !Instant.now().isBefore(expiresAt);
    }

    public boolean isUsedUp() {
        return maxOpens != null && openCount >= maxOpens;
    }

    public void turnOff() {
        turnedOffAt = Instant.now();
    }

    public void turnOn() {
        turnedOffAt = null;
    }
}
