package com.veryplace.access.internal.persistence;

import com.veryplace.access.AccessKind;
import com.veryplace.access.Right;
import java.time.Instant;
import java.util.UUID;

/**
 * One person in the list of a thing.
 *
 * @param id only for this place in the list, so nobody sees the ID of the account
 * @param accountId empty for an invitation by email that nobody opened yet
 * @param email only as long as there is no account
 * @param openedAt empty as long as the thing is new for this person
 */
public record AccessPerson(
        UUID id,
        AccessKind kind,
        UUID itemId,
        UUID ownerId,
        UUID accountId,
        String email,
        Right right,
        boolean cameWithLink,
        Instant givenAt,
        Instant openedAt) {

    public boolean isNew() {
        return openedAt == null;
    }

    /** Leaves out the email, because this could appear in the logs. */
    @Override
    public String toString() {
        return "AccessPerson[id=%s]".formatted(id);
    }
}
