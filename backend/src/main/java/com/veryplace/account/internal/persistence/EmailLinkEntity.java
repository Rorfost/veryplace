package com.veryplace.account.internal.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * The newest link of one kind that we sent to an account by email. Saving a new one replaces the old one.
 *
 * <p>Each kind has its own table, so a link to confirm an email can never change a password.
 */
@MappedSuperclass
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class EmailLinkEntity {

    @Id
    private UUID accountId;

    @Column(nullable = false)
    private byte[] tokenHash;

    @Column(nullable = false)
    private Instant createdAt;

    @Getter
    @Column(nullable = false)
    private Instant expiresAt;

    protected EmailLinkEntity(UUID accountId, byte[] tokenHash, Duration lifetime) {
        this.accountId = accountId;
        this.tokenHash = tokenHash;
        this.createdAt = Instant.now();
        this.expiresAt = createdAt.plus(lifetime);
    }

    public boolean isYoungerThan(Duration age) {
        return Instant.now().isBefore(createdAt.plus(age));
    }

    public boolean isExpired() {
        return !Instant.now().isBefore(expiresAt);
    }

    public boolean accepts(byte[] otherTokenHash) {
        return MessageDigest.isEqual(tokenHash, otherTokenHash) && !isExpired();
    }
}
