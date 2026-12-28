package com.veryplace.feedback.internal.persistence;

import com.veryplace.feedback.WorkStatus;
import com.veryplace.sharing.ReportedItem;
import com.veryplace.sharing.SharedItemKind;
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

/** One shared item that people reported. {@link ReportCaseRepository#createIfMissing} makes a new one. */
@Entity
@Table(name = "report_cases")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReportCaseEntity {

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID sharedItemId;

    /** Empty when a guest shared the item. */
    private UUID itemOwnerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private SharedItemKind itemKind;

    /** The link in the newest report. */
    @Column(nullable = false)
    private String link;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WorkStatus status;

    @Column(nullable = false)
    private Instant lastReportAt;

    /** @param reportedLink what the person saw, such as "/s/raj/my-trip" */
    public ReportEntity addReport(ReportedItem item, String reportedLink, ReportEntity.Message message) {
        ReportEntity report = new ReportEntity(id, reportedLink, item.targetUrl(), message);

        // A guest may have an account by now.
        itemOwnerId = item.ownerId();
        link = reportedLink;
        lastReportAt = report.getCreatedAt();

        if (status == WorkStatus.RESOLVED) {
            status = WorkStatus.NEW;
        }

        return report;
    }

    public void changeStatus(WorkStatus newStatus) {
        status = newStatus;
    }
}
