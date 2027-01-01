package com.veryplace.feedback.internal.persistence;

import com.veryplace.feedback.ReportedKind;
import com.veryplace.feedback.WorkStatus;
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

    /** A collection, a note or a file, or the account of a profile. Empty when the case is about a public link. */
    @Column(updatable = false)
    private UUID thingId;

    /** The link that we blocked to stop the thing. Empty until then. */
    private UUID thingLinkId;

    /** Empty when a guest shared the item. */
    private UUID itemOwnerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private ReportedKind itemKind;

    /** The link in the newest report. Empty when the case is about a thing. */
    private String link;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WorkStatus status;

    @Column(nullable = false)
    private Instant lastReportAt;

    /** Somebody with access reported it, so it may have no public link. */
    public boolean isAboutThing() {
        return thingId != null && !isAboutProfile();
    }

    public boolean isAboutProfile() {
        return itemKind == ReportedKind.PROFILE;
    }

    public void rememberBlockedLink(UUID linkId) {
        thingLinkId = linkId;
    }

    /**
     * @param ownerId a guest who shared the item may have an account by now
     * @param targetUrl where a short link goes now. {@code null} for every other kind
     * @param reportedLink what the person saw, such as "/s/raj/my-guide". {@code null} for a thing
     */
    public ReportEntity addReport(UUID ownerId, String targetUrl, String reportedLink, ReportEntity.Message message) {
        ReportEntity report = new ReportEntity(id, reportedLink, targetUrl, message);

        itemOwnerId = ownerId;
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
