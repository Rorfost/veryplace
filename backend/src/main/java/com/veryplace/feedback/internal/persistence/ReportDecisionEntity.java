package com.veryplace.feedback.internal.persistence;

import com.veryplace.feedback.CaseDecision;
import com.veryplace.sharing.BlockReason;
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

/** What the admin decided, and when. It never changes. A new decision is a new row. */
@Entity
@Table(name = "report_decisions")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReportDecisionEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID caseId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CaseDecision decision;

    /** Only when the admin turned the item off. */
    @Enumerated(EnumType.STRING)
    private BlockReason blockReason;

    @Column(nullable = false)
    private UUID adminId;

    @Column(nullable = false)
    private Instant createdAt;

    public ReportDecisionEntity(UUID caseId, CaseDecision decision, BlockReason blockReason, UUID adminId) {
        this.caseId = caseId;
        this.decision = decision;
        this.blockReason = blockReason;
        this.adminId = adminId;
        this.createdAt = Instant.now();
    }
}
