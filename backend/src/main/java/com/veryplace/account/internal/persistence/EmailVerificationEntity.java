package com.veryplace.account.internal.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** The newest confirmation link of one account. Saving a new one replaces the old one. */
@Entity
@Table(name = "email_verifications")
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EmailVerificationEntity {

    @Id
    private UUID accountId;

    @Column(nullable = false)
    private byte[] tokenHash;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant expiresAt;

    public EmailVerificationEntity(UUID accountId, byte[] tokenHash, Duration lifetime) {
        this.accountId = accountId;
        this.tokenHash = tokenHash;
        this.createdAt = Instant.now();
        this.expiresAt = createdAt.plus(lifetime);
    }

    public boolean isYoungerThan(Duration age) {
        return Instant.now().isBefore(createdAt.plus(age));
    }

    public boolean accepts(byte[] otherTokenHash) {
        return MessageDigest.isEqual(tokenHash, otherTokenHash) && Instant.now().isBefore(expiresAt);
    }
}
