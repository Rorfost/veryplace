package com.veryplace.collections.internal.service;

import com.veryplace.account.AccountService;
import com.veryplace.collections.HiddenReason;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.VisibleThings;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.Place;
import com.veryplace.collections.internal.persistence.PlaceRepository;
import com.veryplace.collections.internal.persistence.SectionRepository;
import com.veryplace.collections.internal.persistence.TickRepository;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.sharing.SharedFiles;
import com.veryplace.sharing.SharedNote;
import com.veryplace.sharing.SharedNotes;
import com.veryplace.sharing.SharedVisits;
import com.veryplace.sharing.SharedWebsites;
import com.veryplace.sharing.Visit;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Shared collections for visitors. Every method checks the visit again, so everything stops at once when the owner closes
 * the link.
 *
 * <p>Do not call it inside a transaction, because it can ask Google about websites.
 */
@Service
@RequiredArgsConstructor
public class SharedCollectionService {

    /** Every download uses our traffic. High enough for a college, where many people share one network. */
    private static final RateLimit FILES_PER_HOUR = new RateLimit("shared-collection-file", 300, Duration.ofHours(1));

    private final SharedVisits visits;
    private final CollectionRepository collections;
    private final PlaceRepository places;
    private final SectionRepository sections;
    private final TickRepository ticks;
    private final AllThings things;
    private final HiddenThings hiddenThings;
    private final VisibleThings visibleThings;
    private final SharedWebsites websites;
    private final SharedNotes notes;
    private final SharedFiles files;
    private final AccountService accounts;
    private final RateLimiter rateLimiter;

    /** @param accountId the visitor. {@code null} without an account */
    public SharedCollection find(String visitKey, UUID accountId) {
        Visit visit = visits.check(visitKey);

        // It can be in the trash. For a visitor, this is the same as a link that is turned off.
        CollectionEntity collection = collections
                .findByIdAndAccountId(visit.contentId(), visit.ownerId())
                .orElseThrow(SharedItemTurnedOffException::new);

        List<PlacedThing> visible = findVisible(visit);
        Set<UUID> usedSections =
                visible.stream().map(thing -> thing.place().sectionId()).collect(Collectors.toSet());

        return new SharedCollection(
                collection,
                collection.isShowsOwner() ? findOwner(visit.ownerId()) : null,
                sections.findIn(collection.getId()).stream()
                        .filter(section -> usedSections.contains(section.id()))
                        .toList(),
                visible,
                accountId == null ? null : ticks.findIn(collection.getId(), accountId));
    }

    public SharedNote findNote(String visitKey, UUID noteId) {
        Visit visit = visits.check(visitKey);

        checkVisible(visit, ThingKind.NOTE, noteId);

        return notes.find(visit.ownerId(), noteId).orElseThrow(ThingNotFoundException::new);
    }

    /** @return the address where the browser gets the content in the next minutes */
    public String allowDownload(String visitKey, UUID fileId, String visitorAddress) {
        Visit visit = visits.check(visitKey);

        checkVisible(visit, ThingKind.FILE, fileId);
        rateLimiter.check(FILES_PER_HOUR, visitorAddress);

        return files.allowDownload(visit, fileId);
    }

    private List<PlacedThing> findVisible(Visit visit) {
        List<Place> shared = places.findIn(visit.contentId()).stream()
                .filter(place -> !place.isPrivate())
                .toList();

        List<PlacedThing> found = things.findForVisitors(visit.ownerId(), shared);

        websites.checkAgain(found.stream()
                .filter(placed -> placed.thing().kind() == ThingKind.BOOKMARK)
                .map(placed -> placed.thing().url())
                .toList());

        Map<UUID, HiddenReason> hidden = hiddenThings.find(
                visit.ownerId(), found.stream().map(PlacedThing::place).toList());

        return found.stream()
                .filter(placed -> !hidden.containsKey(placed.place().id()))
                .toList();
    }

    private void checkVisible(Visit visit, ThingKind kind, UUID thingId) {
        if (!visibleThings.canVisitorsSee(visit.contentId(), kind, thingId)) {
            throw new ThingNotFoundException();
        }
    }

    /** Never the email address. */
    private SharedCollection.Owner findOwner(UUID ownerId) {
        return accounts.findById(ownerId)
                .map(owner -> new SharedCollection.Owner(
                        owner.name(), accounts.findUsername(ownerId).orElse(null)))
                .orElse(null);
    }
}
