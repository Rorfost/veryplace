package com.veryplace.account.internal.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Duration;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** The "forgot password" link of one account. */
@Entity
@Table(name = "password_resets")
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PasswordResetEntity extends EmailLinkEntity {

    public PasswordResetEntity(UUID accountId, byte[] tokenHash, Duration lifetime) {
        super(accountId, tokenHash, lifetime);
    }
}
