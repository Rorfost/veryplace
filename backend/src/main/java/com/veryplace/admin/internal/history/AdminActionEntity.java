package com.veryplace.admin.internal.history;

import com.veryplace.account.AccountBlockReason;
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

/** One thing that the admin did. It never changes. */
@Entity
@Immutable
@Table(name = "admin_actions")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class AdminActionEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID adminId;

    /** Empty when it was about nobody, or when somebody without an account shared a reported item. */
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AdminActionKind kind;

    /** Only when the admin stopped something. */
    @Enumerated(EnumType.STRING)
    private AccountBlockReason reason;

    /** What the admin wrote about it. Users never see it. */
    private String note;

    /** Only for a username that the admin took away. */
    private String username;

    /** Only for a decision about a report. */
    private UUID reportCaseId;

    /** Only for a background job that the admin started. */
    private String job;

    @Column(nullable = false)
    private Instant createdAt;

    AdminActionEntity(AdminAction action) {
        this.adminId = action.adminId();
        this.accountId = action.accountId();
        this.kind = action.kind();
        this.reason = action.reason();
        this.note = action.note();
        this.username = action.username();
        this.reportCaseId = action.reportCaseId();
        this.job = action.job();
        this.createdAt = Instant.now();
    }
}
