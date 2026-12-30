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

/**
 * One shared item that people reported. {@link ReportCaseRepository} makes a new one. It is about a public link, or about
 * a thing that somebody with access reported.
 */
@Entity
@Table(name = "report_cases")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReportCaseEntity {

    @Id
    private UUID id;

    /** Empty when the case is about a thing. */
    @Column(updatable = false)
    private UUID sharedItemId;

    /** A collection, a note or a file. Empty when the case is about a public link. */
    @Column(updatable = false)
    private UUID thingId;

    /** The link that we blocked to stop the thing. Empty until then. */
    private UUID thingLinkId;

    /** Empty when a guest shared the item. */
    private UUID itemOwnerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private SharedItemKind itemKind;

    /** The link in the newest report. Empty when the case is about a thing. */
    private String link;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WorkStatus status;

    @Column(nullable = false)
    private Instant lastReportAt;

    public boolean isAboutThing() {
        return thingId != null;
    }

    public void rememberBlockedLink(UUID linkId) {
        thingLinkId = linkId;
    }

    /** @param reportedLink what the person saw, such as "/s/raj/my-trip". {@code null} for a thing */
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
