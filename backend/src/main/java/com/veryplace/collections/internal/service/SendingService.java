package com.veryplace.collections.internal.service;

import com.veryplace.account.AccountService;
import com.veryplace.collections.ThingKind;
import com.veryplace.collections.WaitingFiles;
import com.veryplace.collections.internal.persistence.CollectingRepository;
import com.veryplace.collections.internal.persistence.CollectingRules;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.Sender;
import com.veryplace.collections.internal.persistence.WaitingThing;
import com.veryplace.common.RateLimit;
import com.veryplace.common.RateLimiter;
import com.veryplace.common.WebsiteAddress;
import com.veryplace.sharing.SharedVisits;
import com.veryplace.sharing.Visit;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

/**
 * For somebody who opened a link that only collects. Every method checks the visit again, so everything stops at once when
 * the owner closes the link.
 *
 * <p>Do not call it inside a transaction, because an upload takes seconds.
 */
@Service
@RequiredArgsConstructor
public class SendingService {

    /** Things that wait in one collection. */
    static final int MAX_WAITING = 100;

    private static final DataSize LARGEST_FILE_OF_A_GUEST = DataSize.ofMegabytes(10);

    /** A browser can always say that it is a new one, so the network has a limit too. */
    private static final RateLimit PER_GUEST = new RateLimit("send-guest", 10, Duration.ofDays(1));

    /** High enough for a class in a college, where many people share one network. */
    private static final RateLimit PER_NETWORK = new RateLimit("send-network", 100, Duration.ofDays(1));

    private static final RateLimit PER_ACCOUNT = new RateLimit("send-account", 100, Duration.ofDays(1));

    private final SharedVisits visits;
    private final CollectionRepository collections;
    private final CollectingRepository collecting;
    private final CollectingService collectingService;
    private final ThingsForOthers thingsForOthers;
    private final WaitingFiles files;
    private final AccountService accounts;
    private final RateLimiter rateLimiter;
    private final TransactionOperations transactions;

    public CollectingPage find(String visitKey, Sender sender) {
        CollectionEntity collection = findCollection(visitKey);
        CollectingRules rules = collecting.findRules(collection.getId());
        List<WaitingThing> own = collecting.findFrom(collection.getId(), sender);

        return new CollectingPage(
                collection,
                collection.isShowsOwner() ? findOwner(collection.getAccountId()) : null,
                rules,
                Math.max(0, rules.maxThings() - own.size()),
                rules.showsThings() ? thingsForOthers.find(collection.getAccountId(), collection.getId()) : List.of(),
                collectingService.withFiles(own));
    }

    /** @param network where the person is, for the limits */
    public void sendNote(String visitKey, Sender sender, String network, String title, String text) {
        CollectionEntity collection = findToSend(visitKey, sender, network);

        save(collection.getId(), sender, describe(ThingKind.NOTE, title, text, null, null));
    }

    /** @param url may start without "https://" */
    public void sendWebsite(String visitKey, Sender sender, String network, String title, String url) {
        String address = WebsiteAddress.read(url)
                .map(WebsiteAddress::toString)
                .filter(clean -> clean.length() <= WebsiteAddress.MAX_LENGTH)
                .orElseThrow(InvalidWebsiteException::new);
        CollectionEntity collection = findToSend(visitKey, sender, network);

        save(collection.getId(), sender, describe(ThingKind.BOOKMARK, title, null, address, null));
    }

    public void sendFile(String visitKey, Sender sender, String network, MultipartFile content) {
        if (sender.accountId() == null && content.getSize() > LARGEST_FILE_OF_A_GUEST.toBytes()) {
            throw new GuestFileTooLargeException();
        }

        CollectionEntity collection = findToSend(visitKey, sender, network);

        files.receive(
                collection.getAccountId(),
                sender.accountId(),
                content,
                file -> save(collection.getId(), sender, describe(ThingKind.FILE, file.name(), null, null, file.id())));
    }

    /** Only as long as it waits. After that, it belongs to the owner. */
    public void takeBack(String visitKey, Sender sender, UUID id) {
        CollectionEntity collection = findCollection(visitKey);

        transactions.executeWithoutResult(_ -> {
            lock(collection.getId());

            WaitingThing thing = collecting.findFrom(collection.getId(), sender).stream()
                    .filter(own -> own.id().equals(id) && !own.isKept())
                    .findFirst()
                    .orElseThrow(WaitingThingNotFoundException::new);

            files.refuse(collection.getAccountId(), CollectingService.filesOf(List.of(thing)));
            collecting.delete(collection.getId(), List.of(id));
        });
    }

    private CollectionEntity findToSend(String visitKey, Sender sender, String network) {
        CollectionEntity collection = findCollection(visitKey);
        CollectingRules rules = collecting.findRules(collection.getId());

        if (sender.accountId() == null) {
            checkGuest(sender, rules);
            rateLimiter.check(PER_GUEST, HexFormat.of().formatHex(sender.keyHash()));
            rateLimiter.check(PER_NETWORK, network);
        } else {
            rateLimiter.check(PER_ACCOUNT, sender.accountId().toString());
        }

        // Also before a slow upload. The transaction at the end checks it once more.
        checkSpace(collection.getId(), sender);

        return collection;
    }

    private static void checkGuest(Sender sender, CollectingRules rules) {
        if (rules.needsLogin()) {
            throw new AddingNeedsLoginException();
        }

        if (sender.name() == null || sender.keyHash() == null) {
            throw new SenderNameNeededException();
        }
    }

    private void save(UUID collectionId, Sender sender, WaitingThing thing) {
        transactions.executeWithoutResult(_ -> {
            // Two things at the same moment must not pass the limits together.
            lock(collectionId);
            checkSpace(collectionId, sender);
            collecting.add(collectionId, thing, sender);
        });
    }

    private void checkSpace(UUID collectionId, Sender sender) {
        if (collecting.findFrom(collectionId, sender).size()
                >= collecting.findRules(collectionId).maxThings()) {
            throw new SenderLimitException();
        }

        if (collecting.countWaiting(collectionId) >= MAX_WAITING) {
            throw new WaitingListFullException();
        }
    }

    private void lock(UUID collectionId) {
        collections.findAndLockOfAnybody(collectionId).orElseThrow(SharedItemTurnedOffException::new);
    }

    private CollectionEntity findCollection(String visitKey) {
        Visit visit = visits.checkCollecting(visitKey);

        // It can be in the trash. For a visitor, this is the same as a link that is turned off.
        return collections
                .findByIdAndAccountId(visit.contentId(), visit.ownerId())
                .orElseThrow(SharedItemTurnedOffException::new);
    }

    /** Never the email address. */
    private SharedCollection.Owner findOwner(UUID ownerId) {
        return accounts.findById(ownerId)
                .map(owner -> new SharedCollection.Owner(
                        owner.name(), accounts.findUsername(ownerId).orElse(null)))
                .orElse(null);
    }

    private static WaitingThing describe(ThingKind kind, String title, String text, String url, UUID fileId) {
        return new WaitingThing(null, kind, title, text, url, fileId, null, null, null, null);
    }
}
