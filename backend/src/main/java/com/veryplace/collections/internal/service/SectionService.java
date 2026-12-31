package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessService;
import com.veryplace.access.Right;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.Place;
import com.veryplace.collections.internal.persistence.PlaceRepository;
import com.veryplace.collections.internal.persistence.Section;
import com.veryplace.collections.internal.persistence.SectionRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The headings in a collection, such as "Day 1". A section is never a collection inside a collection. */
@Service
@RequiredArgsConstructor
public class SectionService {

    /** More would be a sign that these are really several collections. */
    public static final int MAX_SECTIONS = 50;

    private final CollectionRepository collections;
    private final SectionRepository sections;
    private final PlaceRepository places;
    private final AccessService access;

    /** At the end of the collection. */
    @Transactional
    public Section create(UUID accountId, UUID collectionId, String title) {
        CollectionEntity collection = findAndLock(accountId, collectionId);

        if (sections.findIn(collectionId).size() >= MAX_SECTIONS) {
            throw new TooManySectionsException();
        }

        collection.markAsChanged();

        return sections.add(collectionId, title);
    }

    @Transactional
    public void rename(UUID accountId, UUID collectionId, UUID sectionId, String title) {
        CollectionEntity collection = findAndLock(accountId, collectionId);
        findOrder(collectionId, sectionId);

        sections.rename(sectionId, title);
        collection.markAsChanged();
    }

    /**
     * Moves a section with everything in it.
     *
     * @param afterSectionId the section right before the new place. {@code null} makes it the first one
     */
    @Transactional
    public void move(UUID accountId, UUID collectionId, UUID sectionId, UUID afterSectionId) {
        CollectionEntity collection = findAndLock(accountId, collectionId);
        List<UUID> order = findOrder(collectionId, sectionId);

        if (afterSectionId != null && !order.contains(afterSectionId)) {
            throw new SectionNotFoundException();
        }

        if (sectionId.equals(afterSectionId)) {
            return;
        }

        order.remove(sectionId);
        order.add(order.indexOf(afterSectionId) + 1, sectionId);

        sections.sort(order);
        collection.markAsChanged();
    }

    /** Only the heading goes. Its things come to the end of the section before it, or to the start of the collection. */
    @Transactional
    public void delete(UUID accountId, UUID collectionId, UUID sectionId) {
        CollectionEntity collection = findAndLock(accountId, collectionId);
        List<UUID> order = findOrder(collectionId, sectionId);

        List<Place> all = places.findIn(collectionId);
        int index = order.indexOf(sectionId);

        places.sort(all.stream().map(Place::id).toList());
        places.moveToSection(
                all.stream()
                        .filter(place -> sectionId.equals(place.sectionId()))
                        .map(Place::id)
                        .toList(),
                index == 0 ? null : order.get(index - 1));

        sections.delete(sectionId);
        collection.markAsChanged();
    }

    private List<UUID> findOrder(UUID collectionId, UUID sectionId) {
        List<UUID> order = new ArrayList<>(
                sections.findIn(collectionId).stream().map(Section::id).toList());

        if (!order.contains(sectionId)) {
            throw new SectionNotFoundException();
        }

        return order;
    }

    private CollectionEntity findAndLock(UUID accountId, UUID collectionId) {
        return access.open(accountId, collections.findAndLockOfAnybody(collectionId), Right.EDIT)
                .orElseThrow(CollectionNotFoundException::new);
    }
}
