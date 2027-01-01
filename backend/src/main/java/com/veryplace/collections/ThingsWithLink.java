package com.veryplace.collections;

import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Collections and single things for a page that shows many of them with their public links, such as a profile. It never says
 * if visitors may open the link, so ask {@link SharedItem} for that.
 */
public interface ThingsWithLink {

    /** Empty when the thing has no link, is in the trash, or belongs to somebody else. */
    Optional<SharedItem> findLink(UUID ownerId, SharedItemKind kind, UUID thingId);

    /** Leaves out things in the trash. In no order. */
    List<ThingWithLink> describe(UUID ownerId, SharedItemKind kind, Collection<UUID> thingIds);

    /**
     * @param name can be empty, such as for an empty note
     * @param text the description, or the start of a long text. Can be empty
     * @param things how many things visitors find in a collection. Empty for every other kind
     * @param coverPattern only for a collection with one of our patterns
     * @param coverPictureId only for a collection with an own picture
     */
    record ThingWithLink(
            UUID id, String name, String text, Integer things, CoverPattern coverPattern, UUID coverPictureId) {}
}
