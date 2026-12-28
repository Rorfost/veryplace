package com.veryplace.account.internal.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Duration;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** The link to restore one deleted account. */
@Entity
@Table(name = "account_restores")
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AccountRestoreEntity extends EmailLinkEntity {

    public AccountRestoreEntity(UUID accountId, byte[] tokenHash, Duration lifetime) {
        super(accountId, tokenHash, lifetime);
    }
}
