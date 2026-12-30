package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.CopyRules;
import com.veryplace.account.AccountService;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.VisibleThings;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.FollowerRepository;
import com.veryplace.collections.internal.persistence.SectionRepository;
import com.veryplace.collections.internal.persistence.TickRepository;
import com.veryplace.common.FrontendProperties;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.sharing.OpenedNoteResponse;
import com.veryplace.sharing.SharedFiles;
import com.veryplace.sharing.SharedNotes;
import com.veryplace.sharing.SharedVisits;
import com.veryplace.sharing.SharingService;
import com.veryplace.sharing.Visit;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import java.time.Duration;
import java.util.List;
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
    private final SectionRepository sections;
    private final TickRepository ticks;
    private final FollowerRepository followers;
    private final ThingsForOthers thingsForOthers;
    private final VisibleThings visibleThings;
    private final SharedNotes notes;
    private final SharedFiles files;
    private final AccountService accounts;
    private final CopyRules copyRules;
    private final RateLimiter rateLimiter;
    private final SharingService sharing;
    private final FrontendProperties frontend;

    /** @param accountId the visitor. {@code null} without an account */
    public SharedCollection find(String visitKey, UUID accountId) {
        Visit visit = visits.check(visitKey);

        // It can be in the trash. For a visitor, this is the same as a link that is turned off.
        CollectionEntity collection = collections
                .findByIdAndAccountId(visit.contentId(), visit.ownerId())
                .orElseThrow(SharedItemTurnedOffException::new);

        List<PlacedThing> visible = thingsForOthers.find(visit.ownerId(), collection.getId());
        Set<UUID> usedSections =
                visible.stream().map(thing -> thing.place().sectionId()).collect(Collectors.toSet());

        return new SharedCollection(
                collection,
                collection.isShowsOwner() ? findOwner(visit.ownerId()) : null,
                sections.findIn(collection.getId()).stream()
                        .filter(section -> usedSections.contains(section.id()))
                        .toList(),
                visible,
                visit.canEdit(),
                copyRules.isAllowed(visit.ownerId(), AccessKind.COLLECTION, collection.getId()),
                accountId != null && followers.isFollowing(collection.getId(), accountId),
                accountId == null ? null : ticks.findIn(collection.getId(), accountId),
                visit.pictureKey());
    }

    public OpenedNoteResponse findNote(String visitKey, UUID noteId) {
        Visit visit = visits.check(visitKey);

        checkVisible(visit, ThingKind.NOTE, noteId);

        return notes.find(visit.ownerId(), noteId)
                .map(note -> OpenedNoteResponse.from(note, visit.addressOfPicturesIn(noteId)))
                .orElseThrow(ThingNotFoundException::new);
    }

    /** @return the address where the browser gets the content in the next minutes */
    public String allowDownload(String visitKey, UUID fileId, String visitorAddress) {
        Visit visit = visits.check(visitKey);

        checkVisible(visit, ThingKind.FILE, fileId);
        rateLimiter.check(FILES_PER_HOUR, visitorAddress);

        return files.allowDownload(visit, fileId);
    }

    /** The address of the link that opened this visit. It works also after the owner changes the name of the link. */
    public String findCodeUrl(String pictureKey) {
        Visit visit = visits.checkPictures(pictureKey);

        return frontend.addressOf(sharing.find(visit.ownerId(), visit.itemId()).codePath());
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
