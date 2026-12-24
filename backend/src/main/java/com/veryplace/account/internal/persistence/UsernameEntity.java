package com.veryplace.account.internal.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * One row in the usernames table: the current username of an account, or the one before it.
 *
 * <p>To add a row, use {@link UsernameRepository#take}. It is safe when two users want the same name.
 */
@Entity
@Table(name = "usernames")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UsernameEntity {

    @Id
    private String username;

    @Column(nullable = false)
    private UUID accountId;

    /** Empty for the current username. */
    private Instant reservedUntil;

    public boolean belongsTo(UUID accountId) {
        return this.accountId.equals(accountId);
    }

    /** The account gets another username. Nobody else can take this one for some time. */
    public void replace(Duration reservedFor) {
        reservedUntil = Instant.now().plus(reservedFor);
    }
}
