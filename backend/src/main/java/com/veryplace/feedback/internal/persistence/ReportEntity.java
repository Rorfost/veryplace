package com.veryplace.feedback.internal.persistence;

import com.veryplace.feedback.ReportReason;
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

/** One report about a shared item. It says nothing about who sent it, only the email if this person wants an answer. */
@Entity
@Table(name = "content_reports")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReportEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    /** All reports about the same item have the same case. */
    @Column(nullable = false)
    private UUID caseId;

    /** Empty for a report about a thing, see {@link ReportCaseEntity}. */
    private String link;

    /** The proof for a short link, because the owner can send it to another website later. */
    private String targetUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReportReason reason;

    private String details;

    private String reporterEmail;

    @Column(nullable = false)
    private Instant createdAt;

    /** When the team got an email about it, or when the admin decided. Empty until then. */
    private Instant teamToldAt;

    /** When this person got our decision by email. Empty until then, and always without an email. */
    private Instant answeredAt;

    /** Only {@link ReportCaseEntity#addReport} makes a report, so the case always knows about it. */
    ReportEntity(UUID caseId, String link, String targetUrl, Message message) {
        this.caseId = caseId;
        this.link = link;
        this.targetUrl = targetUrl;
        this.reason = message.reason();
        this.details = message.details();
        this.reporterEmail = message.email();
        this.createdAt = Instant.now();
    }

    /** What the person typed. */
    public record Message(ReportReason reason, String details, String email) {

        /** Leaves everything out, because this could appear in the logs. */
        @Override
        public String toString() {
            return "Message[hidden]";
        }
    }
}
