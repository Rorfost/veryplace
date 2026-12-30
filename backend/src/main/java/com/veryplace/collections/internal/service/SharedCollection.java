package com.veryplace.collections.internal.service;

import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.Section;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * What a visitor sees.
 *
 * @param owner {@code null} when the owner does not want to show a name
 * @param sections only the ones that have something for visitors
 * @param canEdit true when the visitor can edit with an own account
 * @param canSaveCopy the owner lets people save an own copy
 * @param tickedPlaces the own progress of the visitor. {@code null} without an account, because then the browser has it
 */
public record SharedCollection(
        CollectionEntity collection,
        Owner owner,
        List<Section> sections,
        List<PlacedThing> things,
        boolean canEdit,
        boolean canSaveCopy,
        Set<UUID> tickedPlaces) {

    /** @param username {@code null} for somebody who did not choose one yet */
    public record Owner(String name, String username) {}
}
