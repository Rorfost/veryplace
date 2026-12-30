package com.veryplace.collections.internal.service;

import com.veryplace.access.AccessKind;
import com.veryplace.sharing.SharedFiles;
import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharingService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The public link of a collection, a note or a file. A file knows its link, and all other links know their thing. */
@Component
@RequiredArgsConstructor
class ThingLinks {

    private final SharingService sharing;
    private final SharedFiles files;

    Optional<SharedItem> find(UUID ownerId, AccessKind kind, UUID itemId) {
        if (kind != AccessKind.FILE) {
            return Optional.ofNullable(
                    sharing.findLinksTo(ownerId, List.of(itemId)).get(itemId));
        }

        return files.findFilesWithLink(ownerId).entrySet().stream()
                .filter(link -> link.getValue().equals(itemId))
                .findFirst()
                .map(link -> sharing.find(ownerId, link.getKey()));
    }
}
