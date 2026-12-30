package com.veryplace.sharing;

import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The rules for everything that people share. They are only here, so a link, a text, a secret and a file all work in the
 * same way.
 *
 * <p>This service does not know the content. Each kind keeps its content in its own table, together with the ID of the
 * shared item.
 */
public interface SharingService {

    /**
     * Stops someone who shares too much. All kinds count together. Call it before every {@link #share}, and before a
     * transaction starts.
     */
    void checkLimits(UUID accountId);

    /**
     * Saves the rules for something new that a user shares, and gives it a link. Call it in the same transaction that
     * saves the content.
     *
     * @param name the end of the link, such as "my-trip". Without a name, the link has only a code
     */
    SharedItem share(UUID accountId, SharedItemKind kind, String name, AccessRules rules);

    /**
     * The same for something that exists also without a link, such as a note. Its module does not save the ID of the
     * link, because {@link #findLinksTo} finds it.
     *
     * @param contentId the thing that the link opens. It has no other link yet
     */
    SharedItem share(UUID accountId, SharedItemKind kind, UUID contentId, String name, AccessRules rules);

    /**
     * For a thing that VeryPlace stops and that has no link yet, because {@link #block} needs one. Nobody opens the thing
     * with it, also not when the block ends. The owner did not ask for it, so no limit counts.
     *
     * @param contentId the same as for {@link #share}
     */
    SharedItem shareTurnedOff(UUID accountId, SharedItemKind kind, UUID contentId);

    /**
     * The links to things such as notes. The keys are the IDs of the things. A thing without a link is not in the
     * result.
     */
    Map<UUID, SharedItem> findLinksTo(UUID accountId, Collection<UUID> contentIds);

    /**
     * For things that are gone for good. A link that VeryPlace blocked stays, so an admin can still see and undo the
     * block.
     */
    void deleteLinksTo(UUID accountId, Collection<UUID> contentIds);

    /**
     * Checks all rules, counts one open and gives back the content. Never show any part of the content without it. The
     * visitor gets an error when one of the rules does not allow it.
     *
     * <p>A bot does not count, because it is not a person. When the item has a limit, a bot counts too. Otherwise anyone
     * could pretend to be one and open the item again and again.
     *
     * <p>Checking a password is slow, so call it before a transaction starts.
     *
     * @param password what the visitor typed, or {@code null}
     * @param content reads the content, only when the visitor may see it. It runs in the transaction that counts the open,
     *     so a secret can delete itself there
     */
    <T> T open(UUID itemId, String password, Visitor visitor, Supplier<T> content);

    /** Says what a visitor needs before {@link #open}. Refuses a closed item, and counts nothing. */
    OpenRules look(UUID itemId);

    /**
     * For content that a visitor loads a moment after {@link #open}, such as a file. Refuses a closed item, but not one
     * without an open left, because this visitor may have used the last one.
     */
    void checkStillOpen(UUID itemId);

    /**
     * Everything of one kind that the user shares, 20 at a time. The newest is first.
     *
     * @param cursor the last item of the page before, or {@code null} for the first page
     */
    SharedItemPage findPage(UUID accountId, SharedItemKind kind, UUID cursor);

    /** Every link of these kinds that works now. The newest is first. */
    List<OpenLink> findOpen(UUID accountId, Collection<SharedItemKind> kinds);

    /** For a kind that searches its own content. Leaves out what does not belong to the user. */
    List<SharedItem> findAll(UUID accountId, Collection<UUID> itemIds);

    SharedItem find(UUID accountId, UUID itemId);

    /**
     * How often people opened the item, for its owner.
     *
     * @param days how many, together with today
     * @param timeZone decides when a day starts
     */
    AnalyticsResponse findAnalytics(UUID accountId, UUID itemId, int days, ZoneId timeZone);

    /** Stops someone who changes too much. Call it before every {@link #change}, and before a transaction starts. */
    void checkChangeLimit(UUID accountId);

    /** Changes the rules of the owner. Refuses an item that VeryPlace blocked. */
    SharedItem change(UUID accountId, UUID itemId, RuleChanges changes);

    /**
     * Deletes the item for good, and its content too when that table has "ON DELETE CASCADE". Its name is free again.
     * Refuses an item that VeryPlace blocked.
     */
    void delete(UUID accountId, UUID itemId);

    /**
     * For content that is gone for good, such as a file after its time in the trash. An item that VeryPlace blocked
     * stays, so an admin can still see and undo the block.
     *
     * @return false when the item is blocked. Then the same content must not come back in a new item
     */
    boolean deleteUnlessBlocked(UUID itemId);

    /**
     * VeryPlace stops the item at once, for example after a report. The owner cannot undo this. Only an admin may do it,
     * so check that first.
     */
    void block(UUID itemId, BlockReason reason);

    /** Says if VeryPlace blocked one of these items. For content that must not come back in a new item. */
    boolean isAnyBlocked(Collection<UUID> itemIds);

    /** The ones of these items that VeryPlace blocked. */
    Set<UUID> findBlockedAmong(Collection<UUID> itemIds);

    /** Everything of this user that VeryPlace blocked. Call it before the account is removed for good. */
    List<UUID> findBlocked(UUID accountId);

    /** For a mistake. The rules of the owner still count, so an item that the owner turned off stays closed. */
    void unblock(UUID itemId);

    /**
     * For an automatic check of the website behind a link. Blocks the item, and unblocks it when the website is fine
     * again. A block that a person made always stays.
     */
    void blockWhileDangerous(UUID itemId, boolean isDangerous);
}
