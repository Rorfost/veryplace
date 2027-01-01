package com.veryplace.access.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.AccessService;
import com.veryplace.access.CannotJoinException;
import com.veryplace.access.CopyRules;
import com.veryplace.access.MyAccess;
import com.veryplace.access.OwnedThing;
import com.veryplace.access.Right;
import com.veryplace.access.SharedByOwner;
import com.veryplace.access.SharedReference;
import com.veryplace.access.ThingChanged;
import com.veryplace.access.ThingDirectory;
import com.veryplace.access.internal.persistence.AccessBlockRepository;
import com.veryplace.access.internal.persistence.AccessPeopleRepository;
import com.veryplace.access.internal.persistence.AccessPerson;
import com.veryplace.account.AccountService;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultAccessService implements AccessService {

    private static final int MAX_FOR_SEARCH = 200;

    private final AccessPeopleRepository people;
    private final AccessBlockRepository blocks;
    private final ThingDirectory things;
    private final AccountService accounts;
    private final CopyRules copyRules;
    private final ApplicationEventPublisher events;

    @Override
    @Transactional(readOnly = true)
    public <T extends OwnedThing> Optional<T> open(UUID accountId, Optional<T> found, Right needed) {
        if (found.isEmpty()) {
            return found;
        }

        if (accountId.equals(found.get().getAccountId())) {
            tellAboutChange(accountId, found.get(), needed);

            return found;
        }

        List<AccessPerson> rights = findRights(accountId, found.get());

        if (rights.isEmpty()) {
            return Optional.empty();
        }

        highestOf(accountId, rights, found.get()).mustInclude(needed);
        rememberFirstVisit(accountId, rights);

        tellAboutChange(accountId, found.get(), needed);

        return found;
    }

    /** Who asks for the right to edit does it to change something now. */
    private void tellAboutChange(UUID accountId, OwnedThing thing, Right needed) {
        if (needed == Right.EDIT) {
            events.publishEvent(new ThingChanged(accountId, thing.getAccountId(), thing.accessKind(), thing.getId()));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isBlocked(UUID accountId, UUID personId) {
        return blocks.isBlocked(accountId, personId);
    }

    @Override
    @Transactional(readOnly = true)
    public MyAccess describe(UUID accountId, OwnedThing thing) {
        UUID ownerId = thing.getAccountId();

        if (accountId.equals(ownerId)) {
            return MyAccess.TO_AN_OWN_THING;
        }

        List<AccessPerson> rights = findRights(accountId, thing);

        return new MyAccess(
                // The access can end between two questions. Then the lowest right shows no button that does not work.
                rights.isEmpty() ? Right.VIEW : highestOf(accountId, rights, thing),
                accounts.findPeople(List.of(ownerId)).get(ownerId),
                copyRules.isAllowed(ownerId, thing.accessKind(), thing.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SharedReference> findSharedWith(UUID accountId) {
        return accounts
                .findById(accountId)
                .map(person -> people.findSharedWith(person, null, MAX_FOR_SEARCH))
                .orElse(List.of())
                .stream()
                .map(shared -> new SharedReference(shared.kind(), shared.itemId(), shared.ownerId()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SharedByOwner> findSharedBy(UUID ownerId) {
        return people.findSharedBy(ownerId);
    }

    @Override
    @Transactional(readOnly = true)
    public int countPeople(UUID ownerId, Collection<UUID> itemIds) {
        return people.countPeople(ownerId, itemIds);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UUID> findAccountInList(UUID ownerId, AccessKind kind, UUID itemId, UUID personId) {
        return people.findById(personId)
                .filter(person -> person.ownerId().equals(ownerId)
                        && person.kind() == kind
                        && person.itemId().equals(itemId))
                .map(AccessPerson::accountId);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, UUID> findPeopleIn(UUID ownerId, AccessKind kind, UUID itemId) {
        return people.findAccountsIn(ownerId, kind, itemId);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> findRemoved(UUID ownerId, AccessKind kind, UUID itemId) {
        return people.findRemoved(ownerId, kind, itemId);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> findOpenForPeople(UUID ownerId, AccessKind kind) {
        return people.findOpenForPeople(ownerId, kind);
    }

    @Override
    @Transactional
    public void joinWithLink(UUID accountId, AccessKind kind, UUID itemId, UUID ownerId) {
        if (accountId.equals(ownerId)) {
            return;
        }

        people.lock(itemId);
        List<AccessPerson> before = people.findPeople(ownerId, kind, itemId);
        boolean isIn = before.stream().anyMatch(person -> accountId.equals(person.accountId()));

        if ((!isIn && before.size() >= PeopleService.MAX_PEOPLE)
                || blocks.isBlocked(accountId, ownerId)
                || !people.join(accountId, ownerId, kind, itemId)) {
            throw new CannotJoinException();
        }
    }

    /** Everything that gives this person access to a thing of somebody else. Empty when nothing does. */
    private List<AccessPerson> findRights(UUID accountId, OwnedThing thing) {
        UUID ownerId = thing.getAccountId();
        AccessKind kind = thing.accessKind();
        Set<UUID> collectionIds =
                kind == AccessKind.COLLECTION ? Set.of() : things.findCollectionsWith(ownerId, kind, thing.getId());

        List<AccessPerson> rights = accounts.findById(accountId)
                .map(person -> people.findRights(person, ownerId, kind, thing.getId(), collectionIds))
                .orElse(List.of());

        // First the cheap question, because most strangers end there.
        boolean isClosed = rights.isEmpty()
                || accounts.findById(ownerId).isEmpty()
                || things.isHidden(ownerId, kind, thing.getId());

        return isClosed ? List.of() : rights;
    }

    private Right highestOf(UUID accountId, List<AccessPerson> rights, OwnedThing thing) {
        AccessKind kind = thing.accessKind();
        Right highest = rights.stream()
                .map(right -> right.kind() == kind ? right.right() : insideACollection(accountId, right, thing))
                .max(Comparator.naturalOrder())
                .orElseThrow();

        return highest.includes(kind.highest()) ? kind.highest() : highest;
    }

    /** Who may only add new things to a collection cannot change the ones of others. */
    private Right insideACollection(UUID accountId, AccessPerson collection, OwnedThing thing) {
        if (collection.right() != Right.ADD) {
            return collection.right();
        }

        return things.findCollectionsWhereAdded(thing.getAccountId(), thing.accessKind(), thing.getId(), accountId)
                        .contains(collection.itemId())
                ? Right.EDIT
                : Right.VIEW;
    }

    private void rememberFirstVisit(UUID accountId, List<AccessPerson> rights) {
        List<UUID> firstTime = rights.stream()
                .filter(AccessPerson::isNew)
                .map(AccessPerson::id)
                .toList();

        if (!firstTime.isEmpty()) {
            events.publishEvent(new ThingOpened(accountId, firstTime));
        }
    }
}
