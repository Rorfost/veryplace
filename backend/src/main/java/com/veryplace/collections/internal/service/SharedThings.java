package com.veryplace.collections.internal.service;

import com.veryplace.collections.Thing;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.Things;
import com.veryplace.sharing.SharedContent;
import com.veryplace.sharing.SharedContents;
import com.veryplace.sharing.SharedItemKind;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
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

    private Thing toThing(SharedContent content) {
        return new Thing(kind, content.item().id(), content.name(), content.text(), content.url(), null, null);
    }
}
