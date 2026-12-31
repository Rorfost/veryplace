package com.veryplace.collections.internal.service;

import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharingService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The link in the share box of a collection, a note or a file. */
@Component
@RequiredArgsConstructor
class ThingLinks {

    private final SharingService sharing;

    Optional<SharedItem> find(UUID ownerId, UUID itemId) {
        return Optional.ofNullable(sharing.findLinksTo(ownerId, List.of(itemId)).get(itemId));
    }
}
