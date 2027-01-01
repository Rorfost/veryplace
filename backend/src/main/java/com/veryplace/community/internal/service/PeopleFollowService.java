package com.veryplace.community.internal.service;

import com.veryplace.access.AccessService;
import com.veryplace.access.PersonBlocked;
import com.veryplace.account.AccountService;
import com.veryplace.account.Person;
import com.veryplace.collections.PublicCollections;
import com.veryplace.collections.PublicCollections.Filter;
import com.veryplace.community.internal.persistence.Follow;
import com.veryplace.community.internal.persistence.PeopleFollowerRepository;
import com.veryplace.community.internal.service.FollowPage.FollowedOrFollower;
import com.veryplace.profiles.PublicPeople;
import com.veryplace.profiles.PublicPerson;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * People follow each other to find new public collections. Everybody sees how many, but only the followed person sees who.
 *
 * <p>This is not the same as following one collection: there is no email.
 */
@Service
@RequiredArgsConstructor
public class PeopleFollowService {

    private static final int PAGE_SIZE = 50;

    private final PeopleFollowerRepository followers;
    private final PublicCollections collections;
    private final PublicPeople people;
    private final AccountService accounts;
    private final AccessService access;

    /** Does nothing for the user itself, and for somebody who follows already. */
    @Transactional
    public void follow(UUID accountId, UUID personId) {
        if (accountId.equals(personId)) {
            return;
        }

        if (access.isBlocked(personId, accountId)) {
            throw new FollowingNotPossibleException();
        }

        followers.add(accountId, personId);
    }

    @Transactional
    public void stop(UUID accountId, UUID personId) {
        followers.remove(accountId, personId);
    }

    /** The person does not hear about it, and can follow again. */
    @Transactional
    public void removeFollower(UUID accountId, UUID followerId) {
        if (!followers.removeFollower(accountId, followerId)) {
            throw new FollowerNotFoundException();
        }
    }

    @Transactional(readOnly = true)
    public boolean isFollowing(UUID accountId, UUID personId) {
        return followers.isFollowing(accountId, personId);
    }

    /** @param readerId {@code null} without a login */
    @Transactional(readOnly = true)
    public PersonNumbers count(UUID personId, UUID readerId) {
        long open =
                collections.findNewest(new Filter(null, null, Set.of(personId)), null, PublicCollections.MAX).stream()
                        .filter(collection -> collection.path() != null)
                        .count();

        return new PersonNumbers(
                (int) open,
                followers.countFollowers(personId),
                followers.countFollowed(personId),
                readerId != null && followers.isFollowing(readerId, personId),
                personId.equals(readerId));
    }

    @Transactional(readOnly = true)
    public FollowPage findFollowers(UUID accountId, UUID before) {
        return describe(accountId, followers.findFollowers(accountId, before, PAGE_SIZE + 1), Follow::accountId);
    }

    @Transactional(readOnly = true)
    public FollowPage findFollowed(UUID accountId, UUID before) {
        return describe(accountId, followers.findFollowed(accountId, before, PAGE_SIZE + 1), Follow::followedId);
    }

    /** Leaves out accounts that do not work now, so a page can have less people. */
    private FollowPage describe(UUID readerId, List<Follow> found, Function<Follow, UUID> personOf) {
        List<Follow> page = found.stream().limit(PAGE_SIZE).toList();
        List<UUID> ids = page.stream().map(personOf).toList();
        Map<UUID, Person> persons = accounts.findPeople(ids);
        Map<UUID, PublicPerson> profiles = people.findAll(ids);
        Set<UUID> followed = followers.findFollowedIds(readerId);

        return new FollowPage(
                page.stream()
                        .filter(follow -> persons.containsKey(personOf.apply(follow)))
                        .map(follow -> {
                            UUID personId = personOf.apply(follow);
                            Person person = persons.get(personId);

                            return new FollowedOrFollower(
                                    follow.id(),
                                    person.name(),
                                    person.username(),
                                    profiles.get(personId),
                                    followed.contains(personId));
                        })
                        .toList(),
                found.size() > PAGE_SIZE ? page.getLast().id() : null);
    }

    /** From now on, none of the two follows the other. */
    @EventListener
    void forget(PersonBlocked event) {
        followers.remove(event.personId(), event.accountId());
        followers.remove(event.accountId(), event.personId());
    }
}
