package com.veryplace.feedback.internal.persistence;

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

    @Column(nullable = false)
    private UUID sharedItemId;

    /** Empty when a guest shared the item. */
    private UUID itemOwnerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SharedItemKind itemKind;

    @Column(nullable = false)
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

    /** @param link what the person saw, such as "/s/raj/my-trip" */
    public ReportEntity(ReportedItem item, String link, ReportReason reason, String details, String reporterEmail) {
        this.sharedItemId = item.id();
        this.itemOwnerId = item.ownerId();
        this.itemKind = item.kind();
        this.targetUrl = item.targetUrl();
        this.link = link;
        this.reason = reason;
        this.details = details;
        this.reporterEmail = reporterEmail;
        this.createdAt = Instant.now();
    }
}
