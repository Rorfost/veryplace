package com.veryplace.collections.internal.web;

import com.veryplace.collections.ThingKind;
import com.veryplace.collections.internal.service.ThingReference;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** @param inside one thing of the shared collection. Empty for everything that the link opened */
record SaveFromLinkRequest(@Valid @Schema(nullable = true) SavedThing inside) {

    record SavedThing(@NotNull ThingKind kind, @NotNull UUID id) {}

    /** @return {@code null} for everything */
    ThingReference toReference() {
        return inside == null ? null : new ThingReference(inside.kind(), inside.id());
    }
}
