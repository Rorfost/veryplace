package com.veryplace.collections.internal.service;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Makes a collection out of a {@link ReadyStart}. After that, it is a normal collection. */
@Service
@RequiredArgsConstructor
public class ReadyStartService {

    private final AllThings things;
    private final FullCollections fullCollections;

    /** Returns the ID of the new collection. */
    @Transactional
    public UUID use(UUID accountId, ReadyStart start) {
        List<FullCollections.Part> parts = start.getParts().stream()
                .map(part -> new FullCollections.Part(
                        part.title(),
                        part.things().stream()
                                .map(thing -> things.make(accountId, thing))
                                .toList()))
                .toList();

        return fullCollections.create(accountId, start.getTitle(), start.getDescription(), false, parts);
    }
}
