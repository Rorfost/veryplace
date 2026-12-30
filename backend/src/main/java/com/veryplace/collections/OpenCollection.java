package com.veryplace.collections;

import com.veryplace.access.Right;
import java.util.UUID;

/**
 * A collection for somebody who may open it now.
 *
 * @param accountId who opened it. {@code null} for a visitor without a login
 * @param linkId the link that a visitor used. {@code null} for the owner and for somebody in the list
 * @param isInList true for the owner too
 * @param isRemoved the owner removed this person, so an open link lets them only look
 */
public record OpenCollection(
        UUID id, UUID ownerId, UUID accountId, Right right, UUID linkId, boolean isInList, boolean isRemoved) {

    public boolean isOwner() {
        return right == Right.OWNER;
    }

    /** For everything that counts for one person, such as a vote. */
    public boolean canTakePart() {
        return accountId != null && !isRemoved;
    }
}
