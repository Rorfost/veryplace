package com.veryplace.collections;

import java.util.UUID;

/** What a list of things says about a collection. */
public record CollectionName(UUID id, String name) {

    /** Leaves out the name, because this could appear in the logs. */
    @Override
    public String toString() {
        return "CollectionName[%s]".formatted(id);
    }
}
