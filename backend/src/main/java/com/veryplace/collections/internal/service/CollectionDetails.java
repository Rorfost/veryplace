package com.veryplace.collections.internal.service;

import com.veryplace.collections.HiddenReason;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.Section;
import com.veryplace.sharing.ShareLink;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A collection for somebody who may open it. Who is not the owner gets no private things and no hidden ones.
 *
 * @param things in the order of the user, with all sections
 * @param tickedPlaces the own progress of this person. Empty without steps
 * @param share {@code null} for a collection without a link, and for everybody but the owner
 * @param hidden for each place, why visitors do not get the thing. Empty when nobody else can open it
 * @param followers how many people follow it. Always 0 for everybody but the owner
 * @param isFollowing always false for the owner
 */
public record CollectionDetails(
        CollectionEntity collection,
        List<Section> sections,
        List<PlacedThing> things,
        Set<UUID> tickedPlaces,
        ShareLink share,
        Map<UUID, HiddenReason> hidden,
        int followers,
        boolean isFollowing) {}
