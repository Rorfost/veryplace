package com.veryplace.feedback.internal.persistence;

import com.veryplace.common.Browser;
import com.veryplace.feedback.FeedbackKind;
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
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.UuidGenerator;

/**
 * One message from a user to us.
 *
 * <p>Saves only the columns that changed. Without this, a new status could remove a picture that arrived a moment before.
 */
@Entity
@DynamicUpdate
@Table(name = "feedback")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FeedbackEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FeedbackKind kind;

    @Column(nullable = false)
    private String message;

    /** Empty when we do not know it. The same is true for everything about the browser. */
    private String page;

    private String browser;

    private String system;

    private Integer windowWidth;

    private Integer windowHeight;

    /** Empty when there is none, or when it was too old. */
    private UUID screenshotId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WorkStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    /** When the team got an email about new messages. Empty until then. */
    private Instant teamToldAt;

    public FeedbackEntity(UUID accountId, FeedbackKind kind, String message) {
        this.accountId = accountId;
        this.kind = kind;
        this.message = message;
        this.status = WorkStatus.NEW;
        this.createdAt = Instant.now();
    }

    /** Helps us to see a problem in the same way as the user. */
    public void addPlace(String page, Browser browser, Integer windowWidth, Integer windowHeight) {
        this.page = page;
        this.browser = browser.name();
        this.system = browser.system();
        this.windowWidth = windowWidth;
        this.windowHeight = windowHeight;
    }

    /** A new one takes the place of the one before. */
    public void changeScreenshot(UUID screenshotId) {
        this.screenshotId = screenshotId;
    }

    public void changeStatus(WorkStatus newStatus) {
        status = newStatus;
    }
}
