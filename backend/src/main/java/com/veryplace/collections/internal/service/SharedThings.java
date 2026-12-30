package com.veryplace.collections.internal.service;

import com.veryplace.collections.HiddenReason;
import com.veryplace.collections.NewThing;
import com.veryplace.collections.Thing;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.Things;
import com.veryplace.sharing.BlockReason;
import com.veryplace.sharing.SharedContent;
import com.veryplace.sharing.SharedContents;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.WholeContent;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

/** Things that exist only together with their link. */
@RequiredArgsConstructor
abstract class SharedThings implements Things {

    private final SharedContents contents;
    private final ThingKind kind;
    private final SharedItemKind sharedKind;

    @Override
    public ThingKind kind() {
        return kind;
    }

    @Override
    public List<Thing> find(UUID ownerId, Collection<UUID> thingIds) {
        return contents.find(ownerId, sharedKind, thingIds).stream()
                .map(this::toThing)
                .toList();
    }

    @Override
    public Set<UUID> findExisting(UUID ownerId, Collection<UUID> thingIds) {
        return contents.findExisting(ownerId, sharedKind, thingIds);
    }

    /**
     * With a password or a limit, only the address. The name of a link can be its website, and then nobody would need the
     * password.
     */
    @Override
    public List<Thing> findForVisitors(UUID ownerId, Collection<UUID> thingIds) {
        return contents.find(ownerId, sharedKind, thingIds).stream()
                .map(content -> isProtected(content.item()) ? toThing(content, null, null) : toThing(content))
                .toList();
    }

    /** These things are their links. When the link is closed, there is nothing to see. */
    @Override
    public Map<UUID, HiddenReason> findHidden(UUID ownerId, Collection<UUID> thingIds) {
        return contents.find(ownerId, sharedKind, thingIds).stream()
                .map(SharedContent::item)
                .filter(item -> item.status() != SharedItemStatus.ACTIVE)
                .collect(Collectors.toMap(SharedItem::id, SharedThings::whyHidden));
    }

    @Override
    public Map<UUID, NewThing> describeForSaving(UUID ownerId, Collection<UUID> thingIds) {
        List<UUID> open = contents.find(ownerId, sharedKind, thingIds).stream()
                .map(SharedContent::item)
                .filter(item -> item.status() == SharedItemStatus.ACTIVE && !isProtected(item))
                .map(SharedItem::id)
                .toList();

        return contents.findWhole(ownerId, sharedKind, open).stream()
                .collect(Collectors.toMap(WholeContent::id, this::toNewThing));
    }

    /** What the person keeps when the link is closed one day. */
    protected abstract NewThing toNewThing(WholeContent content);

    private static HiddenReason whyHidden(SharedItem item) {
        if (item.status() != SharedItemStatus.BLOCKED) {
            return HiddenReason.LINK_CLOSED;
        }

        return item.blockReason() == BlockReason.DANGEROUS_WEBSITE
                ? HiddenReason.DANGEROUS_WEBSITE
                : HiddenReason.BLOCKED;
    }

    private static boolean isProtected(SharedItem item) {
        return item.hasPassword() || item.maxOpens() != null;
    }

    private Thing toThing(SharedContent content) {
        return toThing(content, content.name(), content.text());
    }

    private Thing toThing(SharedContent content, String name, String text) {
        return new Thing(kind, content.item().id(), name, text, content.url(), null, null);
    }
}
