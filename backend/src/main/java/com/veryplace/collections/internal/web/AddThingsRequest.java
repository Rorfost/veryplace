package com.veryplace.collections.internal.web;

import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.service.ThingReference;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** @param things what goes into the collection, in this order */
record AddThingsRequest(
        @NotEmpty @Size(max = 100, message = "must have at most 100 things")
        List<@NotNull @Valid AddedThing> things) {

    record AddedThing(@NotNull ThingKind kind, @NotNull UUID id) {}

    List<ThingReference> toReferences() {
        return things.stream()
                .map(thing -> new ThingReference(thing.kind(), thing.id()))
                .toList();
    }
}
