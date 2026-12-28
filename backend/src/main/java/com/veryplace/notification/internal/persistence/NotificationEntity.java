package com.veryplace.notification.internal.persistence;

import com.veryplace.notification.NotificationKind;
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
import org.hibernate.annotations.UuidGenerator;

/** One thing that we told a user about. It never has the words of the message. */
@Entity
@Table(name = "notifications")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NotificationEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationKind kind;

    /** The thing that it is about, such as a task. */
    @Column(nullable = false)
    private UUID sourceId;

    /** The moment that the user chose for it. */
    @Column(nullable = false)
    private Instant dueAt;

    /** All things of one email have the same time. */
    @Column(nullable = false)
    private Instant sentAt;

    public NotificationEntity(UUID accountId, NotificationKind kind, UUID sourceId, Instant dueAt, Instant sentAt) {
        this.accountId = accountId;
        this.kind = kind;
        this.sourceId = sourceId;
        this.dueAt = dueAt;
        this.sentAt = sentAt;
    }
}
