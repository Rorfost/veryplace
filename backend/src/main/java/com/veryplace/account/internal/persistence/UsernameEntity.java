package com.veryplace.account.internal.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * One row in the usernames table: the current username of an account, or an old one. An old username stays with its
 * owner forever, because it can be in links that people still have.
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
    private Instant replacedAt;

    public boolean belongsTo(UUID accountId) {
        return this.accountId.equals(accountId);
    }

    public boolean isCurrent() {
        return replacedAt == null;
    }

    /** The user chose another username. This one still belongs to them. */
    public void replace(Instant now) {
        replacedAt = now;
    }
}
