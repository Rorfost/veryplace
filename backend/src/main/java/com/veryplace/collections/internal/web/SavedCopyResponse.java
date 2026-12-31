package com.veryplace.collections.internal.web;

import com.veryplace.access.AccessKind;
import com.veryplace.collections.internal.service.SavedCopy;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/**
 * @param kind what the copy is
 * @param leftOut the things of a collection that have no copy
 */
record SavedCopyResponse(AccessKind kind, UUID id, List<ThingWithoutCopy> leftOut) {

    static SavedCopyResponse from(SavedCopy copy) {
        return new SavedCopyResponse(
                copy.kind(),
                copy.id(),
                copy.leftOut().stream()
                        .map(thing -> new ThingWithoutCopy(thing.name(), thing.reason()))
                        .toList());
    }

    /** @param name empty when even the name is behind a password */
    record ThingWithoutCopy(@Schema(nullable = true) String name, SavedCopy.Reason reason) {}
}
