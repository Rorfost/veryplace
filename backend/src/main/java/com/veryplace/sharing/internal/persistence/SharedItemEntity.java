package com.veryplace.sharing.internal.persistence;

import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.LinkRole;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedItemStatus;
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
 * The rules of one shared item, and how often it was opened.
 *
 * <p>Saves only the columns that changed. Without this, turning an item off could overwrite an open that was counted a
 * moment before.
 */
@Entity
@DynamicUpdate
@Table(name = "shared_items")
@Getter
// Only for Hibernate.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SharedItemEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    /** Empty when a guest shared it, so somebody without an account. */
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private SharedItemKind kind;

    /** What the link opens, such as a note. Empty for a kind that exists only with its link. */
    @Column(updatable = false)
    private UUID contentId;

    /** The last part of the public link. It never changes, because people keep old links. */
    @Column(nullable = false, updatable = false)
    private String code;

    /** The end of the link that the user chose. Empty when the link has only the code. */
    private String name;

    /** The end of the link that a guest chose, such as "my-guide" in /s/my-guide. It stays when the item gets an owner. */
    @Column(updatable = false)
    private String guestName;

    /** Only the browser of the guest knows the key. Empty when the item belongs to an account. */
    private byte[] guestKeyHash;

    /** Nobody can open the item before this time. Empty when it works at once. */
    private Instant opensAt;

    /** Empty when the item has no end date. */
    private Instant expiresAt;

    /** Empty when the item has no password. */
    private String passwordHash;

    /** Empty when there is no limit. */
    private Integer maxOpens;

    /** Only {@link SharedItemRepository#countOpen} changes it. */
    @Column(nullable = false)
    private long openCount;

    /** Everybody can edit who has the link and a login. Only for notes and collections. */
    @Column(nullable = false)
    private boolean visitorsCanEdit;

    /** The owner turned it off. */
    private Instant turnedOffAt;

    /** VeryPlace stopped it. The owner cannot change this. */
    private Instant blockedAt;

    @Enumerated(EnumType.STRING)
    private BlockReason blockReason;

    @Column(nullable = false)
    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LinkRole role = LinkRole.MAIN;

    /** What the owner calls this link. Empty for none. */
    private String label;

    /** The owner closed the whole thing, so the link opens again together with it. */
    @Column(nullable = false)
    private boolean closedWithThing;

    public SharedItemEntity(
            UUID accountId,
            SharedItemKind kind,
            UUID contentId,
            String code,
            String name,
            Instant expiresAt,
            String passwordHash,
            Integer maxOpens) {

        this.accountId = accountId;
        this.kind = kind;
        this.contentId = contentId;
        this.code = code;
        this.name = name;
        this.expiresAt = expiresAt;
        this.passwordHash = passwordHash;
        this.maxOpens = maxOpens;
        this.createdAt = Instant.now();
    }

    /** One more link to a thing that has a link already, or a link that collects. */
    public SharedItemEntity withRole(LinkRole newRole, String newLabel) {
        role = newRole;
        label = newLabel;

        return this;
    }

    /** @param time {@code null} when it works at once */
    public SharedItemEntity opensAt(Instant time) {
        opensAt = time;
        return this;
    }

    /** Something without an owner. It has only the basic rules, and always an end. */
    public static SharedItemEntity ofGuest(
            SharedItemKind kind, String code, String guestName, byte[] guestKeyHash, Instant expiresAt) {

        SharedItemEntity item = new SharedItemEntity(null, kind, null, code, null, expiresAt, null, null);

        item.guestName = guestName;
        item.guestKeyHash = guestKeyHash;

        return item;
    }

    public boolean isFromGuest() {
        return accountId == null;
    }

    /** From now on, it is like everything else that this user shares. */
    public void moveToAccount(UUID newAccountId) {
        accountId = newAccountId;
        guestKeyHash = null;
        expiresAt = null;
    }

    /** The link that works without a username, such as "/s/my-guide" or "/s/k7m2xq9r". */
    public String getPublicPath() {
        return "/s/" + (guestName == null ? code : guestName);
    }

    public boolean isBlocked() {
        return blockedAt != null;
    }

    /** When several things stop the item, the first one counts. */
    public SharedItemStatus getStatus() {
        if (isBlocked()) {
            return SharedItemStatus.BLOCKED;
        }

        if (turnedOffAt != null) {
            return SharedItemStatus.TURNED_OFF;
        }

        if (opensAt != null && Instant.now().isBefore(opensAt)) {
            return SharedItemStatus.NOT_OPEN_YET;
        }

        if (expiresAt != null && !Instant.now().isBefore(expiresAt)) {
            return SharedItemStatus.EXPIRED;
        }

        if (maxOpens != null && openCount >= maxOpens) {
            return SharedItemStatus.USED_UP;
        }

        return SharedItemStatus.ACTIVE;
    }

    /** @param newName {@code null} removes the name, so only the code is left */
    public void rename(String newName) {
        name = newName;
    }

    /** @param newOpeningDate {@code null} when the item works at once */
    public void changeOpeningDate(Instant newOpeningDate) {
        opensAt = newOpeningDate;
    }

    /** @param newEndDate {@code null} when the item has no end */
    public void changeEndDate(Instant newEndDate) {
        expiresAt = newEndDate;
    }

    /** @param newPasswordHash {@code null} when everyone can open the item */
    public void changePassword(String newPasswordHash) {
        passwordHash = newPasswordHash;
    }

    /** @param newLimit {@code null} when there is no limit */
    public void changeOpenLimit(Integer newLimit) {
        maxOpens = newLimit;
    }

    public void changeVisitorsCanEdit(boolean canEdit) {
        visitorsCanEdit = canEdit;
    }

    public void block(BlockReason reason) {
        blockedAt = Instant.now();
        blockReason = reason;
    }

    public void unblock() {
        blockedAt = null;
        blockReason = null;
    }

    public void turnOff() {
        turnedOffAt = Instant.now();
        closedWithThing = false;
    }

    /** Only until the thing opens again. */
    public void closeWithThing() {
        turnOff();
        closedWithThing = true;
    }

    /** The main link of the thing is gone, and this one takes its place in the share box. */
    public void becomeMain() {
        role = LinkRole.MAIN;
    }

    /** @param newLabel {@code null} removes it */
    public void changeLabel(String newLabel) {
        label = newLabel;
    }

    public void turnOn() {
        turnedOffAt = null;
        closedWithThing = false;
    }
}
