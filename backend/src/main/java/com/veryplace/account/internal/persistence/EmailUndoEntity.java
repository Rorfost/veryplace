package com.veryplace.account.internal.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Duration;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** What the account had before the last email change, and the link that brings it back. */
@Entity
@Table(name = "email_undos")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EmailUndoEntity extends EmailLinkEntity {

    @Column(nullable = false)
    private String oldEmail;

    private String oldGoogleId;

    public EmailUndoEntity(UUID accountId, String oldEmail, String oldGoogleId, byte[] tokenHash, Duration lifetime) {
        super(accountId, tokenHash, lifetime);
        this.oldEmail = oldEmail;
        this.oldGoogleId = oldGoogleId;
    }
}
