package com.veryplace.access.internal.service;

import com.veryplace.access.internal.persistence.AccessPeopleRepository;
import com.veryplace.common.BackgroundJob;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Forgets the emails of people who did not come. It is the same with and without an account, so it says nothing. */
@Component
@RequiredArgsConstructor
class OldInvitations {

    private static final Duration KEPT_FOR = Duration.ofDays(30);

    private final AccessPeopleRepository people;

    @BackgroundJob("delete-old-invitations")
    @Transactional
    public void deleteOld() {
        people.deleteEmailsFromBefore(Instant.now().minus(KEPT_FOR));
    }
}
