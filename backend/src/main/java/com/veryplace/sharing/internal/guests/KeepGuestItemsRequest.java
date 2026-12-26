package com.veryplace.sharing.internal.guests;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** What the browser of a guest remembers. */
record KeepGuestItemsRequest(@NotEmpty @Size(max = 100) List<@NotNull @Valid Item> items) {

    record Item(@NotNull UUID id, @NotBlank @Size(max = 100) String key) {

        /** Leaves the key out, so it can never appear in the logs. */
        @Override
        public String toString() {
            return "Item[id=%s]".formatted(id);
        }
    }
}
