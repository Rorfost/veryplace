package com.veryplace.account.internal.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A username that we took away from an account. Nobody can choose it again. */
@Entity
@Table(name = "banned_usernames")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BannedUsernameEntity {

    @Id
    private String username;

    @Column(nullable = false)
    private Instant bannedAt;

    public BannedUsernameEntity(String username) {
        this.username = username;
        this.bannedAt = Instant.now();
    }
}
