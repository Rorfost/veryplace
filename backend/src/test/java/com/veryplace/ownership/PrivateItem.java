package com.veryplace.ownership;

import java.util.Map;
import java.util.UUID;

/**
 * One kind of private data, such as notes. Tells {@link OwnershipCheck} how to create one.
 *
 * <p>Write one for every new kind, in the tests of its module, and add it to {@link OwnershipTests}.
 */
public interface PrivateItem {

    /** The address of one item, as in its controller: {@code /api/v1/notes/{noteId}}. */
    String address();

    /** Saves a new item for this user. Returns its real address, such as {@code /api/v1/notes/0199…}. */
    String create(UUID ownerId) throws Exception;

    /** A correct body for every address that needs one: {@code "PATCH /api/v1/notes/{noteId}"} and its JSON. */
    default Map<String, String> bodies() {
        return Map.of();
    }
}
