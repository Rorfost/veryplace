package com.veryplace.access.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import com.veryplace.access.ThingDirectory;
import com.veryplace.access.internal.persistence.AccessPeopleRepository;
import com.veryplace.access.internal.persistence.AccessPerson;
import com.veryplace.account.AccountService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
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
        checkRight(kind, right);

        if (accountId.equals(ownerId)) {
            throw new OwnAccessException();
        }

        people.lock(itemId);
        List<AccessPerson> before = people.findPeople(ownerId, kind, itemId);

        if (before.size() >= MAX_PEOPLE
                && before.stream().noneMatch(person -> person.accountId().equals(accountId))) {
            throw new TooManyPeopleException();
        }

        people.save(accountId, ownerId, kind, itemId, right);
    }

    /** @param personId the place in the list */
    @Transactional
    public void change(UUID ownerId, AccessKind kind, UUID itemId, UUID personId, Right right) {
        UUID accountId = findPerson(ownerId, kind, itemId, personId).accountId();
        checkRight(kind, right);

        people.save(accountId, ownerId, kind, itemId, right);
    }

    /** From now on, every request of this person looks like the thing does not exist. */
    @Transactional
    public void takeAway(UUID ownerId, AccessKind kind, UUID itemId, UUID personId) {
        UUID accountId = findPerson(ownerId, kind, itemId, personId).accountId();

        people.delete(accountId, ownerId, kind, itemId);
    }

    /** In the order in which they came. */
    @Transactional(readOnly = true)
    public List<AccessPerson> findPeople(UUID ownerId, AccessKind kind, UUID itemId) {
        checkOwner(ownerId, kind, itemId);

        return people.findPeople(ownerId, kind, itemId);
    }

    private AccessPerson findPerson(UUID ownerId, AccessKind kind, UUID itemId, UUID personId) {
        return findPeople(ownerId, kind, itemId).stream()
                .filter(person -> person.id().equals(personId))
                .findFirst()
                .orElseThrow(PersonNotInListException::new);
    }

    private void checkOwner(UUID ownerId, AccessKind kind, UUID itemId) {
        if (!kind.hasPeople()
                || !things.findNames(ownerId, kind, List.of(itemId)).containsKey(itemId)) {
            throw new SharedThingNotFoundException();
        }
    }

    private static void checkRight(AccessKind kind, Right right) {
        if (right == Right.ADD || right == Right.OWNER || !kind.highest().includes(right)) {
            throw new RightNotPossibleException();
        }
    }
}
