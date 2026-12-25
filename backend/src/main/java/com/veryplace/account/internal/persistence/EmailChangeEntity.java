package com.veryplace.account.internal.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Duration;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** The new email of an account, and the link that confirms it. */
@Entity
@Table(name = "email_changes")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EmailChangeEntity extends EmailLinkEntity {

    @Column(nullable = false)
    private String newEmail;

    public EmailChangeEntity(UUID accountId, String newEmail, byte[] tokenHash, Duration lifetime) {
        super(accountId, tokenHash, lifetime);
        this.newEmail = AccountEntity.cleanEmail(newEmail);
    }
}
