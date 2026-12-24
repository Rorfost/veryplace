package com.veryplace.account.internal.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Duration;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** The link to confirm the email of one account. */
@Entity
@Table(name = "email_verifications")
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EmailVerificationEntity extends EmailLinkEntity {

    public EmailVerificationEntity(UUID accountId, byte[] tokenHash, Duration lifetime) {
        super(accountId, tokenHash, lifetime);
    }
}
