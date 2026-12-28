package com.veryplace.account.internal.persistence;

import com.veryplace.account.AccountBlockReason;
import com.veryplace.account.UserStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

/**
 * One row in the accounts table.
 *
 * <p>Saves only the columns that changed. Without this, a name change could overwrite an email confirmation that another
 * request saved a moment before.
 */
@Entity
@DynamicUpdate
@Table(name = "accounts")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AccountEntity {

    public static final Duration TIME_TO_RESTORE = Duration.ofDays(30);

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String name;

    private String passwordHash;

    private String googleId;

    private Instant emailVerifiedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    private Instant deletedAt;

    /** In UTC. Only for our own numbers, see "Numbers for Each Day" in docs/ARCHITECTURE.md. */
    private LocalDate lastActiveOn;

    /** Empty when the account is not blocked. The same is true for the reason. */
    private Instant blockedAt;

    @Enumerated(EnumType.STRING)
    private AccountBlockReason blockReason;

    /** Empty when the user has no photo. See {@link AccountPhotoEntity}. */
    private UUID photoId;

    /** The password hash is empty for people who only log in with Google. */
    public AccountEntity(String email, String name, String passwordHash) {
        this.email = cleanEmail(email);
        this.name = name;
        this.passwordHash = passwordHash;
    }

    /** The database accepts only lowercase emails. */
    static String cleanEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    /** Accepts any letter case. */
    public boolean hasEmail(String email) {
        return this.email.equals(cleanEmail(email));
    }

    /** Keep it the same as in {@link AccountRepository#search}. */
    public UserStatus getStatus() {
        if (isDeleted()) {
            return UserStatus.DELETED;
        }

        if (isBlocked()) {
            return UserStatus.BLOCKED;
        }

        return isWaitingForVerification() ? UserStatus.WAITING : UserStatus.ACTIVE;
    }

    /** False for a deleted or blocked account. Then nobody can log in to it or change something in it. */
    public boolean isUsable() {
        return !isDeleted() && !isBlocked();
    }

    /** The owner can still restore the account for some time. See {@link #canBeRestored}. */
    public boolean isDeleted() {
        return deletedAt != null;
    }

    /** By its owner. Only the admin can bring back a blocked account. */
    public boolean canBeRestored() {
        return isDeleted() && !isGone() && !isBlocked();
    }

    /** Deleted so long ago that nobody can bring it back, not even the admin. */
    public boolean isGone() {
        return isDeleted() && !Instant.now().isBefore(getRestorableUntil());
    }

    /** Only for a deleted account. */
    public Instant getRestorableUntil() {
        return deletedAt.plus(TIME_TO_RESTORE);
    }

    /** Someone signed up with this email, but its owner has not confirmed it yet. */
    public boolean isWaitingForVerification() {
        return emailVerifiedAt == null && isUsable();
    }

    /** VeryPlace stopped this account. Only the admin can undo it. */
    public boolean isBlocked() {
        return blockedAt != null;
    }

    /** Nobody can log in before the email is confirmed, so there is nothing to block. */
    public boolean canBeBlocked() {
        return !isBlocked() && emailVerifiedAt != null && !isGone();
    }

    public void block(AccountBlockReason reason) {
        blockedAt = Instant.now();
        blockReason = reason;
    }

    public void unblock() {
        blockedAt = null;
        blockReason = null;
    }

    /** Hides the account, but keeps everything in it. */
    public void delete() {
        deletedAt = Instant.now();
    }

    public void restore() {
        deletedAt = null;
    }

    public void rename(String name) {
        this.name = name;
    }

    /** @param newPhotoId {@code null} when the user wants no photo */
    public void changePhoto(UUID newPhotoId) {
        photoId = newPhotoId;
    }

    public void verifyEmail() {
        emailVerifiedAt = Instant.now();
    }

    /** Only for an account that waits for verification. Otherwise a stranger could take it over. */
    public void replaceSignUp(String name, String passwordHash) {
        if (!isWaitingForVerification()) {
            throw new IllegalStateException("This account does not wait for verification");
        }

        this.name = name;
        this.passwordHash = passwordHash;
    }

    /** Only when Google is sure that this person owns the email of the account. */
    public void connectGoogle(String googleId) {
        if (this.googleId != null) {
            throw new IllegalStateException("This account already uses another Google account");
        }

        this.googleId = googleId;
    }

    /**
     * Gives an account that waits for verification to the owner of the email. A stranger may have signed up with it, so
     * the name and the password from the sign-up go away.
     */
    public void confirmWithGoogle(String googleId, String name) {
        replaceSignUp(name, null);
        verifyEmail();
        connectGoogle(googleId);
    }

    /** Only for a user who opened the link in the new inbox, so the new email is confirmed. */
    public void changeEmail(String newEmail) {
        email = cleanEmail(newEmail);
        verifyEmail();
    }

    /**
     * Only for someone who opened the link in the old inbox. Another person may have changed the email, so the logins of
     * that person must not work any more.
     */
    public void undoEmailChange(EmailUndoEntity undo, String passwordHash) {
        changeEmail(undo.getOldEmail());
        this.googleId = undo.getOldGoogleId();
        this.passwordHash = passwordHash;
    }

    /** Only for a user who knows the current password. */
    public void changePassword(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    /**
     * Only for someone who opened a link from an email that we sent. This proves that the email is theirs, so it is
     * confirmed too.
     */
    public void resetPassword(String passwordHash) {
        this.passwordHash = passwordHash;

        if (emailVerifiedAt == null) {
            verifyEmail();
        }
    }
}
