package com.veryplace.access.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.PersonBlocked;
import com.veryplace.access.ThingDirectory;
import com.veryplace.access.internal.persistence.AccessBlockRepository;
import com.veryplace.access.internal.persistence.AccessPeopleRepository;
import com.veryplace.access.internal.persistence.AccessPerson;
import com.veryplace.access.internal.service.SharedWithMe.SharedThing;
import com.veryplace.account.Account;
import com.veryplace.account.AccountService;
import com.veryplace.account.Person;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What other people share with a user, and who is not allowed to do it anymore. */
@Service
@RequiredArgsConstructor
public class SharedWithMeService {

    private static final int PAGE_SIZE = 30;

    private final AccessPeopleRepository people;
    private final AccessBlockRepository blocks;
    private final ThingDirectory things;
    private final AccountService accounts;
    private final ApplicationEventPublisher events;

    /**
     * A page can have less than 30 things, also when there is a next one. It leaves out what the owner deleted.
     *
     * @param after where this page starts, or {@code null} for the first page
     */
    @Transactional(readOnly = true)
    public SharedWithMe find(UUID accountId, UUID after) {
        Optional<Account> me = accounts.findById(accountId);

        if (me.isEmpty()) {
            return new SharedWithMe(List.of(), null);
        }

        List<AccessPerson> found = people.findSharedWith(me.get(), after, PAGE_SIZE + 1);
        List<AccessPerson> page = found.stream().limit(PAGE_SIZE).toList();
        UUID next = found.size() > PAGE_SIZE ? page.getLast().id() : null;

        return new SharedWithMe(describe(page), next);
    }

    /** At most one page, because nobody needs a larger number. */
    @Transactional(readOnly = true)
    public int countNew(UUID accountId) {
        return (int) find(accountId, null).things().stream()
                .filter(thing -> thing.access().isNew())
                .count();
    }

    /** Takes the thing out of my list. I cannot open it anymore, and the owner keeps it. */
    @Transactional
    public void remove(UUID accountId, UUID id) {
        people.endByPerson(findMine(accountId, id).id());
    }

    /** For a click by mistake. It never brings back what the owner ended. */
    @Transactional
    public void bringBack(UUID accountId, UUID id) {
        people.bringBackByPerson(findMine(accountId, id).id());
    }

    /** From now on, nothing from the owner of this thing reaches the user. The owner does not see it. */
    @Transactional
    public void blockOwner(UUID accountId, UUID id) {
        UUID ownerId = findMine(accountId, id).ownerId();

        blocks.block(accountId, ownerId);
        events.publishEvent(new PersonBlocked(accountId, ownerId));
    }

    private AccessPerson findMine(UUID accountId, UUID id) {
        return accounts.findById(accountId)
                .flatMap(me -> people.findOfPerson(me, id))
                .orElseThrow(SharedWithMeNotFoundException::new);
    }

    private List<SharedThing> describe(List<AccessPerson> page) {
        Map<UUID, Person> owners =
                accounts.findPeople(page.stream().map(AccessPerson::ownerId).collect(Collectors.toSet()));
        Map<UUID, String> names = findNames(page);

        return page.stream()
                .filter(access -> owners.containsKey(access.ownerId()))
                .filter(access -> names.containsKey(access.id()))
                .filter(access -> !things.isHidden(access.ownerId(), access.kind(), access.itemId()))
                .map(access -> new SharedThing(access, names.get(access.id()), owners.get(access.ownerId())))
                .toList();
    }

    /** The keys are the places in the lists. One question for each owner and kind. */
    private Map<UUID, String> findNames(List<AccessPerson> page) {
        record Group(UUID ownerId, AccessKind kind) {}

        Map<UUID, String> names = new HashMap<>();
        page.stream()
                .collect(Collectors.groupingBy(access -> new Group(access.ownerId(), access.kind())))
                .forEach((group, accesses) -> {
                    Map<UUID, String> found = things.findNames(
                            group.ownerId(),
                            group.kind(),
                            accesses.stream().map(AccessPerson::itemId).toList());
                    accesses.stream()
                            .filter(access -> found.containsKey(access.itemId()))
                            .forEach(access -> names.put(access.id(), found.get(access.itemId())));
                });

        return names;
    }
}
