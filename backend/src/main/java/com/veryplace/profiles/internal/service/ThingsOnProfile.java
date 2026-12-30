package com.veryplace.profiles.internal.service;

import com.veryplace.collections.ThingsWithLink;
import com.veryplace.collections.ThingsWithLink.ThingWithLink;
import com.veryplace.common.ItemsDeleted;
import com.veryplace.profiles.internal.persistence.ProfileRepository;
import com.veryplace.profiles.internal.persistence.ProfileThing;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemKind;
import com.veryplace.sharing.SharingService;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The collections and single things that a user shows on the page. Everybody must be able to open each of them. */
@Service
@RequiredArgsConstructor
public class ThingsOnProfile {

    static final int MAX_THINGS = 24;

    private final ProfileRepository profiles;
    private final ThingsWithLink things;
    private final SharingService sharing;

    /** In the order of the user. Leaves out things in the trash, and things whose link is gone. */
    List<ShownThing> find(UUID accountId) {
        List<ProfileThing> saved = profiles.findThings(accountId);

        if (saved.isEmpty()) {
            return List.of();
        }

        Map<UUID, SharedItem> links = findLinks(accountId, saved);
        Map<UUID, ThingWithLink> described = describe(accountId, saved);

        return saved.stream()
                .filter(thing -> links.containsKey(thing.linkId()) && described.containsKey(thing.thingId()))
                .map(thing -> {
                    SharedItem link = links.get(thing.linkId());

                    return new ShownThing(thing.kind(), described.get(thing.thingId()), link, WhyHidden.of(link));
                })
                .toList();
    }

    private Map<UUID, SharedItem> findLinks(UUID accountId, List<ProfileThing> saved) {
        return sharing
                .findAll(accountId, saved.stream().map(ProfileThing::linkId).toList())
                .stream()
                .collect(Collectors.toMap(SharedItem::id, Function.identity()));
    }

    /** Asks for each kind only one time. */
    private Map<UUID, ThingWithLink> describe(UUID accountId, List<ProfileThing> saved) {
        Map<SharedItemKind, List<UUID>> idsOfEachKind = saved.stream()
                .collect(Collectors.groupingBy(
                        ProfileThing::kind, Collectors.mapping(ProfileThing::thingId, Collectors.toList())));
        Map<UUID, ThingWithLink> described = new HashMap<>();

        idsOfEachKind.forEach((kind, ids) ->
                things.describe(accountId, kind, ids).forEach(thing -> described.put(thing.id(), thing)));

        return described;
    }

    /** Does nothing when it is on the page already. */
    @Transactional
    public void add(UUID accountId, SharedItemKind kind, UUID thingId) {
        SharedItem link = things.findLink(accountId, kind, thingId).orElseThrow(ProfileThingNotFoundException::new);

        if (WhyHidden.of(link) != null) {
            throw new ProfileThingClosedException();
        }

        profiles.findAndLock(accountId);
        List<ProfileThing> before = profiles.findThings(accountId);
        boolean isNew = before.stream().noneMatch(thing -> thing.linkId().equals(link.id()));

        if (isNew && before.size() >= MAX_THINGS) {
            throw new TooManyProfileThingsException();
        }

        profiles.addThing(accountId, new ProfileThing(link.id(), kind, thingId));
    }

    /** The thing and its link stay as they are. */
    @Transactional
    public void takeAway(UUID accountId, UUID thingId) {
        if (profiles.deleteThings(accountId, List.of(thingId)) == 0) {
            throw new ProfileThingNotFoundException();
        }
    }

    /** @param thingIds in the new order. Things that are missing here come after them, in their old order */
    @Transactional
    public void sort(UUID accountId, List<UUID> thingIds) {
        profiles.findAndLock(accountId);

        List<UUID> linkIds = profiles.findThings(accountId).stream()
                .sorted(Comparator.comparingInt(thing -> placeOf(thing, thingIds)))
                .map(ProfileThing::linkId)
                .toList();

        profiles.sortThings(accountId, linkIds);
    }

    private static int placeOf(ProfileThing thing, List<UUID> thingIds) {
        int place = thingIds.indexOf(thing.thingId());

        return place < 0 ? thingIds.size() : place;
    }

    /** Also runs when the user deletes only the link. A new link does not bring the thing back to the page. */
    @EventListener
    void forget(ItemsDeleted event) {
        profiles.deleteThings(event.accountId(), event.itemIds());
    }
}
