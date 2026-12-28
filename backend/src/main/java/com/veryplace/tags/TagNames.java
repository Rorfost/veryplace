package com.veryplace.tags;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** The names of all tags of one user. */
public record TagNames(Map<UUID, String> names) {

    /** From A to Z. A tag that is gone is left out. */
    public List<String> of(Collection<UUID> tagIds) {
        return tagIds.stream()
                .map(names::get)
                .filter(Objects::nonNull)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }
}
