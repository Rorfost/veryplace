package com.veryplace.access.internal.service;

import com.veryplace.access.internal.persistence.AccessPeopleRepository;
import com.veryplace.account.AccountService;
import com.veryplace.account.PhotoViewers;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** People who share something see the photos of each other. */
@Component
@RequiredArgsConstructor
class SharedPhotos implements PhotoViewers {

    private final AccessPeopleRepository people;
    private final AccountService accounts;

    @Override
    @Transactional(readOnly = true)
    public boolean canSeePhotoOf(UUID viewerId, UUID otherId) {
        return accounts.findById(viewerId)
                .filter(viewer -> people.haveSomethingTogether(viewer, otherId))
                .isPresent();
    }
}
