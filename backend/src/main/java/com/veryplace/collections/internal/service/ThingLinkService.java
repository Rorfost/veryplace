package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.ThingDirectory;
import com.veryplace.common.FrontendProperties;
import com.veryplace.sharing.AccessRules;
import com.veryplace.sharing.AnalyticsResponse;
import com.veryplace.sharing.LinkRole;
import com.veryplace.sharing.RuleChanges;
import com.veryplace.sharing.ShareLink;
import com.veryplace.sharing.SharedFiles;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.errors.SharedItemLockedException;
import com.veryplace.sharing.errors.SharedItemNotFoundException;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * All links to a collection, a note or a file. Each one has its own rules and its own numbers, so the owner can give one to
 * each group of people and stop it alone.
 */
@Service
@RequiredArgsConstructor
public class ThingLinkService {

    private final ThingDirectory things;
    private final SharingService sharing;
    private final SharedFiles files;
    private final FrontendProperties frontend;

    /** The one in the share box is first. */
    @Transactional(readOnly = true)
    public List<ShareLink> find(UUID ownerId, AccessKind kind, UUID itemId) {
        checkExists(ownerId, kind, itemId);

        return sharing.findAllLinksTo(ownerId, itemId).stream()
                .map(this::describe)
                .toList();
    }

    /**
     * @param label {@code null} for none
     * @param name the end of the link. {@code null} gives a link with only a code
     * @throws NoMainLinkException when the thing has no link yet, because the first one comes from the share box
     */
    @Transactional
    public ShareLink add(UUID ownerId, AccessKind kind, UUID itemId, String label, String name, AccessRules rules) {
        checkExists(ownerId, kind, itemId);
        SharedItem main = sharing.findLinksTo(ownerId, List.of(itemId)).get(itemId);

        if (main == null) {
            throw new NoMainLinkException();
        }

        // VeryPlace stopped the thing, so it must not come back with another link.
        if (main.status() == SharedItemStatus.BLOCKED) {
            throw new SharedItemLockedException();
        }

        return describe(sharing.shareAgain(
                ownerId, SharedItemKind.valueOf(kind.name()), itemId, LinkRole.EXTRA, label, name, rules));
    }

    @Transactional
    public ShareLink change(UUID ownerId, AccessKind kind, UUID itemId, UUID linkId, RuleChanges changes) {
        checkLink(ownerId, kind, itemId, linkId);

        return describe(sharing.change(ownerId, linkId, changes));
    }

    /** Deletes the link and its numbers. When it was the one in the share box, the next one takes its place. */
    @Transactional
    public void delete(UUID ownerId, AccessKind kind, UUID itemId, UUID linkId) {
        checkLink(ownerId, kind, itemId, linkId);
        sharing.delete(ownerId, linkId);

        if (kind == AccessKind.FILE) {
            SharedItem main = sharing.findLinksTo(ownerId, List.of(itemId)).get(itemId);
            files.changeMainLink(ownerId, itemId, main == null ? null : main.id());
        }
    }

    /** Also the one that collects. The people in the list keep their access. */
    @Transactional
    public void turnOffAll(UUID ownerId, AccessKind kind, UUID itemId) {
        checkExists(ownerId, kind, itemId);

        sharing.findAllLinksTo(ownerId, itemId).stream()
                .filter(link -> link.status() != SharedItemStatus.BLOCKED)
                .filter(link -> link.status() != SharedItemStatus.TURNED_OFF)
                .forEach(link -> sharing.change(ownerId, link.id(), RuleChanges.turnOff(true)));
    }

    @Transactional(readOnly = true)
    public AnalyticsResponse findAnalytics(
            UUID ownerId, AccessKind kind, UUID itemId, UUID linkId, int days, ZoneId timeZone) {
        checkLink(ownerId, kind, itemId, linkId);

        return sharing.findAnalytics(ownerId, linkId, days, timeZone);
    }

    /** The link with the code. It stays the same when the owner changes the name. */
    @Transactional(readOnly = true)
    public String findCodeUrl(UUID ownerId, AccessKind kind, UUID itemId, UUID linkId) {
        checkLink(ownerId, kind, itemId, linkId);

        return frontend.addressOf(sharing.find(ownerId, linkId).codePath());
    }

    private ShareLink describe(SharedItem item) {
        return new ShareLink(item, frontend.addressOf(item.path()));
    }

    private void checkExists(UUID ownerId, AccessKind kind, UUID itemId) {
        if (!kind.hasPeople()
                || !things.findNames(ownerId, kind, List.of(itemId)).containsKey(itemId)) {
            throw new ThingNotFoundException();
        }
    }

    private void checkLink(UUID ownerId, AccessKind kind, UUID itemId, UUID linkId) {
        checkExists(ownerId, kind, itemId);

        if (sharing.findAllLinksTo(ownerId, itemId).stream()
                .noneMatch(link -> link.id().equals(linkId))) {
            throw new SharedItemNotFoundException();
        }
    }
}
