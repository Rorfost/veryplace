package com.veryplace.ownership;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import java.util.Map;
import java.util.UUID;

/** A kind that the owner can also open for other people. {@link RoleCheck} then tries every address with every right. */
public interface SharedPrivateItem extends PrivateItem {

    /** The lowest right for each address: {@code "PATCH /api/v1/notes/{noteId}/text"}. All others are only for the owner. */
    Map<String, Right> rights();

    /**
     * What the owner gives access to, so somebody reaches the item. It is the item itself or a collection with the item.
     *
     * @param address the real address from {@link #create}
     */
    Shared sharedFor(String address, UUID ownerId);

    record Shared(AccessKind kind, UUID id) {}

    static UUID lastIdOf(String address) {
        return UUID.fromString(address.substring(address.lastIndexOf('/') + 1));
    }
}
