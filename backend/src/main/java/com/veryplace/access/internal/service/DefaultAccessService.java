package com.veryplace.access.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.access.AccessService;
import com.veryplace.access.MyAccess;
import com.veryplace.access.OwnedThing;
import com.veryplace.access.Right;
import com.veryplace.access.ThingDirectory;
import com.veryplace.access.internal.persistence.AccessPeopleRepository;
import com.veryplace.account.AccountService;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class DefaultAccessService implements AccessService {

    private final AccessPeopleRepository people;
    private final ThingDirectory things;
    private final AccountService accounts;

    @Override
    @Transactional(readOnly = true)
    public <T extends OwnedThing> Optional<T> open(UUID accountId, Optional<T> found, Right needed) {
        Optional<Right> right = found.flatMap(thing -> findRight(accountId, thing));

        right.ifPresent(mine -> mine.mustInclude(needed));

        return right.isPresent() ? found : Optional.empty();
    }

    @Override
    @Transactional(readOnly = true)
    public MyAccess describe(UUID accountId, OwnedThing thing) {
        UUID ownerId = thing.getAccountId();

        if (accountId.equals(ownerId)) {
            return MyAccess.TO_AN_OWN_THING;
        }

        return new MyAccess(
                // The access can end between two questions. Then the lowest right shows no button that does not work.
                findRight(accountId, thing).orElse(Right.VIEW),
                accounts.findPeople(List.of(ownerId)).get(ownerId));
    }

    private Optional<Right> findRight(UUID accountId, OwnedThing thing) {
        UUID ownerId = thing.getAccountId();

        if (accountId.equals(ownerId)) {
            return Optional.of(Right.OWNER);
        }

        return findRightOfOther(accountId, ownerId, thing.accessKind(), thing.getId());
    }

    private Optional<Right> findRightOfOther(UUID accountId, UUID ownerId, AccessKind kind, UUID id) {
        Optional<Right> highest = findRights(accountId, ownerId, kind, id).max(Comparator.naturalOrder());

        // First the cheap question, because most strangers end there.
        if (highest.isEmpty() || accounts.findById(ownerId).isEmpty() || things.isHidden(ownerId, kind, id)) {
            return Optional.empty();
        }

        Right right = highest.get();

        return Optional.of(right.includes(kind.highest()) ? kind.highest() : right);
    }

    private Stream<Right> findRights(UUID accountId, UUID ownerId, AccessKind kind, UUID id) {
        Stream<Right> direct = people.findRight(accountId, ownerId, kind, id).stream();

        if (kind == AccessKind.COLLECTION) {
            return direct;
        }

        Set<UUID> collectionIds = things.findCollectionsWith(ownerId, kind, id);
        List<Right> throughCollections = people.findRightsInCollections(accountId, ownerId, collectionIds);

        return Stream.concat(direct, throughCollections.stream().map(DefaultAccessService::insideACollection));
    }

    /** Who may only add new things to a collection cannot change the ones of others. */
    private static Right insideACollection(Right right) {
        return right == Right.ADD ? Right.VIEW : right;
    }
}
