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
 * A collection for its owner.
 *
 * @param things in the order of the user, with all sections
 * @param tickedPlaces the own progress of the owner. Empty without steps
 * @param share {@code null} for a collection without a link
 * @param hidden for each place, why visitors do not get the thing. Empty without a link
 */
public record CollectionDetails(
        CollectionEntity collection,
        List<Section> sections,
        List<PlacedThing> things,
        Set<UUID> tickedPlaces,
        ShareLink share,
        Map<UUID, HiddenReason> hidden) {}
