package com.veryplace.access.internal.service;

import com.veryplace.access.internal.persistence.AccessPeopleRepository;
import com.veryplace.access.internal.persistence.AccessPerson;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * When somebody opens a thing for the first time, it is not new anymore. An invitation by email belongs to this account
 * from then on, and the owner sees the name. Before that, the owner does not know if the email has an account.
 */
@Component
@RequiredArgsConstructor
class FirstVisits {

    private final AccessPeopleRepository people;

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(ThingOpened event) {
        event.personIds().forEach(id -> open(event.accountId(), id));
    }

    private void open(UUID accountId, UUID id) {
        Optional<AccessPerson> found = people.findById(id);

        if (found.isEmpty()) {
            return;
        }

        AccessPerson person = found.get();
        people.lock(person.itemId());

        if (person.email() == null) {
            people.markAsOpened(id);
            return;
        }

        // The owner can have added the same person by username too. Then the higher right stays.
        people.findPerson(accountId, person.ownerId(), person.kind(), person.itemId())
                .filter(same -> same.right().includes(person.right()))
                .ifPresent(same -> people.changeRight(id, same.right()));
        people.deletePerson(accountId, person.ownerId(), person.kind(), person.itemId());
        people.changeEmailToAccount(id, accountId);
    }
}
