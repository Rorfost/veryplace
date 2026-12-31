package com.veryplace.collections.internal.service;

import com.veryplace.collections.OpenCollections;
import com.veryplace.collections.internal.persistence.CollectionEntity;
import com.veryplace.collections.internal.persistence.CollectionRepository;
import com.veryplace.collections.internal.persistence.Follower;
import com.veryplace.collections.internal.persistence.FollowerRepository;
import com.veryplace.common.BackgroundJob;
import com.veryplace.common.DueWork;
import com.veryplace.notification.Notification;
import com.veryplace.notification.NotificationKind;
import com.veryplace.notification.Notifications;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemStatus;
import com.veryplace.sharing.SharingService;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The email about new things in a collection. It has the number and the link, and no word of the owner. */
@Component
@RequiredArgsConstructor
class FollowJobs {

    private static final String JOB = "tell-followers";

    /** A little less than a day, because the job does not run at exactly the same minute. */
    private static final Duration ONE_DAY = Duration.ofHours(23);

    private static final int AT_ONCE = 300;

    private final FollowerRepository followers;
    private final CollectionRepository collections;
    private final ThingsForOthers thingsForOthers;
    private final OpenCollections openCollections;
    private final SharingService sharing;
    private final Notifications notifications;
    private final DueWork dueWork;

    @BackgroundJob(JOB)
    void tellFollowers() {
        dueWork.run(JOB, followers.findWithNews(Instant.now().minus(ONE_DAY), AT_ONCE), this::tell);
    }

    private void tell(UUID followerId) {
        Follower follower = followers.findById(followerId).orElse(null);
        CollectionEntity collection = follower == null
                ? null
                : collections.findById(follower.collectionId()).orElse(null);

        if (collection == null) {
            return;
        }

        Instant now = Instant.now();
        Optional<String> page = findPage(follower, collection);
        long news = page.isEmpty() ? 0 : countNews(follower, collection);

        if (news == 0) {
            // Also when the link is off. What happens in that time is no news later.
            followers.markAsTold(followerId, now, false);

            return;
        }

        var item = new Notification.Item(followerId, now, describe(news), null, page.get());

        if (notifications.send(new Notification(
                follower.accountId(),
                NotificationKind.COLLECTION_NEWS,
                List.of(item),
                "/stop-following#token=" + follower.stopKey()))) {
            followers.markAsTold(followerId, now, true);
        }
    }

    /** Where this person can open the collection now. Empty when it is closed for them. */
    private Optional<String> findPage(Follower follower, CollectionEntity collection) {
        UUID ownerId = collection.getAccountId();
        UUID accountId = follower.accountId();

        if (openCollections.findPeopleIn(ownerId, collection.getId()).contains(accountId)) {
            return Optional.of("/collections/" + collection.getId());
        }

        // The value for somebody in the list is null, so this cannot be Map.of.
        boolean isWelcome = !openCollections
                .findStillWelcome(ownerId, collection.getId(), Collections.singletonMap(accountId, follower.linkId()))
                .isEmpty();

        return !isWelcome
                ? Optional.empty()
                : sharing.findAllLinksTo(ownerId, collection.getId()).stream()
                        .filter(link -> link.id().equals(follower.linkId()))
                        // One without an open left does not open again.
                        .filter(link -> link.status() == SharedItemStatus.ACTIVE)
                        .map(SharedItem::path)
                        .findFirst();
    }

    private long countNews(Follower follower, CollectionEntity collection) {
        return thingsForOthers.find(collection.getAccountId(), collection.getId()).stream()
                .map(PlacedThing::place)
                .filter(place -> place.newsAt().isAfter(follower.toldUntil()))
                .filter(place -> !follower.accountId().equals(place.newsBy()))
                .count();
    }

    private static String describe(long news) {
        return news == 1
                ? "1 thing is new or changed in a collection that you follow."
                : "%d things are new or changed in a collection that you follow.".formatted(news);
    }
}
