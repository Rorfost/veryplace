package com.veryplace.access.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.access.ThingDirectory;
import com.veryplace.access.internal.persistence.AccessPeopleRepository;
import com.veryplace.access.internal.persistence.AccessPerson;
import com.veryplace.account.AccountSecurity;
import com.veryplace.account.AccountSecurity.AccessChange;
import com.veryplace.account.AccountService;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The people in the list of a thing. Only its owner reaches it, so an editor can never share further. */
@Service
@RequiredArgsConstructor
public class PeopleService {

    public static final int MAX_PEOPLE = 50;

    private final AccessPeopleRepository people;
    private final ThingDirectory things;
    private final AccountService accounts;
    private final AccountSecurity security;
    private final ApplicationEventPublisher events;

    /** @param username in small letters */
    @Transactional
    public void add(UUID ownerId, AccessKind kind, UUID itemId, String username, Right right) {
        // First the owner. Otherwise the answer about the username would come for a thing of somebody else too.
        checkOwner(ownerId, kind, itemId);

        UUID accountId = accounts.findIdByUsername(username)
                .filter(found -> accounts.findById(found).isPresent())
                .orElseThrow(UsernameNotFoundException::new);

        give(ownerId, kind, itemId, accountId, right);
    }

    /** Somebody who is in the list already gets the new right. */
    @Transactional
    public void give(UUID ownerId, AccessKind kind, UUID itemId, UUID accountId, Right right) {
        checkOwner(ownerId, kind, itemId);

        if (accountId.equals(ownerId)) {
            throw new OwnAccessException();
        }

        save(
                ownerId,
                kind,
                itemId,
                right,
                person -> accountId.equals(person.accountId()),
                () -> people.savePerson(accountId, ownerId, kind, itemId, right));
    }

    /**
     * Works in the same way with and without an account, so the owner never learns which one it is. The right waits for
     * somebody who logs in with exactly this email.
     */
    @Transactional
    public void invite(UUID ownerId, AccessKind kind, UUID itemId, String email, Right right) {
        checkOwner(ownerId, kind, itemId);

        if (accounts.hasConfirmedEmail(ownerId, email)) {
            throw new OwnAccessException();
        }

        String address = email.toLowerCase(Locale.ROOT);
        save(
                ownerId,
                kind,
                itemId,
                right,
                person -> address.equals(person.email()),
                () -> people.saveEmail(address, ownerId, kind, itemId, right));
    }

    private void save(
            UUID ownerId,
            AccessKind kind,
            UUID itemId,
            Right right,
            Predicate<AccessPerson> isSame,
            Supplier<UUID> insert) {
        checkRight(kind, right);

        people.lock(itemId);
        List<AccessPerson> before = people.findPeople(ownerId, kind, itemId);
        boolean isIn = before.stream().anyMatch(isSame);

        if (!isIn && before.size() >= MAX_PEOPLE) {
            throw new TooManyPeopleException();
        }

        UUID id = insert.get();

        if (!isIn) {
            events.publishEvent(new PersonInvited(id));
        }

        security.recordAccessChange(ownerId, isIn ? AccessChange.CHANGED : AccessChange.GIVEN);
    }

    /** @param personId the place in the list */
    @Transactional
    public void change(UUID ownerId, AccessKind kind, UUID itemId, UUID personId, Right right) {
        AccessPerson person = findPerson(ownerId, kind, itemId, personId);
        checkRight(kind, right);

        people.changeRight(person.id(), right);
        security.recordAccessChange(ownerId, AccessChange.CHANGED);
    }

    /** From now on, every request of this person looks like the thing does not exist. */
    @Transactional
    public void takeAway(UUID ownerId, AccessKind kind, UUID itemId, UUID personId) {
        people.endByOwner(findPerson(ownerId, kind, itemId, personId).id());
        security.recordAccessChange(ownerId, AccessChange.TAKEN_AWAY);
    }

    /** For a click by mistake. The person has the same right as before, and gets no email. */
    @Transactional
    public void bringBack(UUID ownerId, AccessKind kind, UUID itemId, UUID personId) {
        checkOwner(ownerId, kind, itemId);
        people.lock(itemId);

        if (people.findPeople(ownerId, kind, itemId).size() >= MAX_PEOPLE) {
            throw new TooManyPeopleException();
        }

        if (!people.bringBackByOwner(ownerId, kind, itemId, personId)) {
            throw new PersonNotInListException();
        }

        security.recordAccessChange(ownerId, AccessChange.GIVEN);
    }

    /** In the order in which they came. */
    @Transactional(readOnly = true)
    public List<AccessPerson> findPeople(UUID ownerId, AccessKind kind, UUID itemId) {
        checkOwner(ownerId, kind, itemId);

        return people.findPeople(ownerId, kind, itemId);
    }

    /** For the owner, and for somebody in the list who can edit. The emails of invitations are missing. */
    @Transactional(readOnly = true)
    public OthersWithAccess findOthers(UUID accountId, AccessKind kind, UUID itemId) {
        UUID ownerId = things.findNames(accountId, kind, List.of(itemId)).containsKey(itemId)
                ? accountId
                : findOwnerForEditor(accountId, kind, itemId);

        return new OthersWithAccess(
                ownerId,
                people.findPeople(ownerId, kind, itemId).stream()
                        .filter(person -> person.accountId() != null)
                        .toList());
    }

    private UUID findOwnerForEditor(UUID accountId, AccessKind kind, UUID itemId) {
        AccessPerson mine = accounts.findById(accountId)
                .flatMap(person -> people.findRight(person, kind, itemId))
                .filter(right -> isThere(right.ownerId(), kind, itemId))
                .orElseThrow(SharedThingNotFoundException::new);

        mine.right().mustInclude(Right.EDIT);

        return mine.ownerId();
    }

    /** The same rules as for opening it. */
    private boolean isThere(UUID ownerId, AccessKind kind, UUID itemId) {
        return accounts.findById(ownerId).isPresent()
                && things.findNames(ownerId, kind, List.of(itemId)).containsKey(itemId)
                && !things.isHidden(ownerId, kind, itemId);
    }

    private AccessPerson findPerson(UUID ownerId, AccessKind kind, UUID itemId, UUID personId) {
        return findPeople(ownerId, kind, itemId).stream()
                .filter(person -> person.id().equals(personId))
                .findFirst()
                .orElseThrow(PersonNotInListException::new);
    }

    /** Fails when the thing belongs to somebody else, does not exist, or cannot be shared with people. */
    public void checkOwner(UUID ownerId, AccessKind kind, UUID itemId) {
        if (!kind.hasPeople()
                || !things.findNames(ownerId, kind, List.of(itemId)).containsKey(itemId)) {
            throw new SharedThingNotFoundException();
        }
    }

    private static void checkRight(AccessKind kind, Right right) {
        boolean isPossible = right == Right.ADD
                ? kind == AccessKind.COLLECTION
                : right != Right.OWNER && kind.highest().includes(right);

        if (!isPossible) {
            throw new RightNotPossibleException();
        }
    }
}
