package com.veryplace.account.internal.persistence;

import com.veryplace.account.SecurityEventKind;
import com.veryplace.common.Browser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.UuidGenerator;

/** One row in the security_events table. It never changes, because it tells what happened. */
@Entity
@Immutable
@Table(name = "security_events")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SecurityEventEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SecurityEventKind kind;

    /** Empty when we do not know it. The same is true for the system. */
    private String browser;

    private String system;

    @Column(nullable = false)
    private Instant createdAt;

    public SecurityEventEntity(UUID accountId, SecurityEventKind kind, Browser browser) {
        this.accountId = accountId;
        this.kind = kind;
        this.browser = browser.name();
        this.system = browser.system();
        this.createdAt = Instant.now();
    }
}
