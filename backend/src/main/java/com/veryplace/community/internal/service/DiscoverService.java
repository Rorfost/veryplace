package com.veryplace.community.internal.service;

import com.veryplace.collections.PublicCollection;
import com.veryplace.collections.PublicCollections;
import com.veryplace.collections.PublicCollections.Filter;
import com.veryplace.community.internal.persistence.PeopleFollowerRepository;
import com.veryplace.community.internal.persistence.ReactionNumbers;
import com.veryplace.community.internal.persistence.ReactionRepository;
import com.veryplace.profiles.PublicPeople;
import com.veryplace.profiles.PublicPerson;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Finds public collections for everybody.
 *
 * <p>A collection is here only as long as its owner published it, its link works for everybody, and the profile of the owner
 * is public. We look at all three for each page. So when VeryPlace or the owner stops one of them, the collection is gone at
 * once.
 */
@Service
@RequiredArgsConstructor
public class DiscoverService {

    private static final int PAGE_SIZE = 20;

    /** More than a page, because some of them can be closed now. */
    private static final int BATCH = 60;

    /** When so many closed ones come one after the other, the reader asks for the next page. */
    private static final int MAX_BATCHES = 5;

    private final PublicCollections collections;
    private final PublicPeople people;
    private final ReactionRepository reactions;
    private final PeopleFollowerRepository followers;

    /**
     * The newest comes first.
     *
     * @param search words, or a username with or without "@". {@code null} for all
     * @param authorId only collections of this user. {@code null} for everybody
     * @param readerId {@code null} without a login
     */
    public DiscoverPage findNewest(String search, UUID authorId, UUID after, UUID readerId) {
        UUID named = search == null ? null : findNamed(search);

        return findPage(new Filter(search, named, authorId == null ? null : Set.of(authorId)), after, readerId);
    }

    /** From the people who the reader follows. */
    public DiscoverPage findFollowed(UUID readerId, UUID after) {
        Set<UUID> followed = followers.findFollowedIds(readerId);

        return followed.isEmpty()
                ? new DiscoverPage(List.of(), null)
                : findPage(new Filter(null, null, followed), after, readerId);
    }

    /** The ones with the most thanks and saved copies. There is only one page. */
    public DiscoverPage findPopular(UUID readerId) {
        List<UUID> best = reactions.findBest(BATCH);
        Map<UUID, PublicCollection> found = collections.findAmong(best).stream()
                .collect(Collectors.toMap(PublicCollection::id, Function.identity()));
        List<PublicCollection> inOrder =
                best.stream().filter(found::containsKey).map(found::get).toList();

        return new DiscoverPage(
                describe(inOrder, readerId).stream().limit(PAGE_SIZE).toList(), null);
    }

    /** Empty when not everybody can find this collection now. */
    public Optional<ShownCollection> findOne(UUID collectionId, UUID readerId) {
        return describe(collections.findAmong(List.of(collectionId)), readerId).stream()
                .findFirst();
    }

    private UUID findNamed(String search) {
        String name = search.strip();

        return people.findByUsername(name.startsWith("@") ? name.substring(1) : name)
                .orElse(null);
    }

    private DiscoverPage findPage(Filter filter, UUID after, UUID readerId) {
        List<ShownCollection> page = new ArrayList<>();
        UUID last = after;

        for (int batch = 0; batch < MAX_BATCHES; batch++) {
            List<PublicCollection> found = collections.findNewest(filter, last, BATCH);

            for (ShownCollection shown : describe(found, readerId)) {
                if (page.size() == PAGE_SIZE) {
                    return new DiscoverPage(page, page.getLast().collection().id());
                }

                page.add(shown);
            }

            if (found.size() < BATCH) {
                return new DiscoverPage(page, null);
            }

            last = found.getLast().id();
        }

        return new DiscoverPage(page, last);
    }

    /** In the same order. Leaves out what not everybody can open now. */
    private List<ShownCollection> describe(List<PublicCollection> found, UUID readerId) {
        List<PublicCollection> open =
                found.stream().filter(collection -> collection.path() != null).toList();

        if (open.isEmpty()) {
            return List.of();
        }

        List<UUID> ids = open.stream().map(PublicCollection::id).toList();
        Map<UUID, PublicPerson> authors = people.findAll(
                open.stream().map(PublicCollection::ownerId).distinct().toList());
        Map<UUID, ReactionNumbers> numbers = reactions.count(ids);
        Set<UUID> thanked = readerId == null ? Set.of() : reactions.findThankedAmong(readerId, ids);

        return open.stream()
                .filter(collection -> authors.containsKey(collection.ownerId()))
                .map(collection -> new ShownCollection(
                        collection,
                        authors.get(collection.ownerId()),
                        numbers.get(collection.id()),
                        thanked.contains(collection.id()),
                        collection.ownerId().equals(readerId)))
                .toList();
    }
}
