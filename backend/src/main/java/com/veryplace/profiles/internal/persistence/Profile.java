package com.veryplace.profiles.internal.persistence;

import com.veryplace.sharing.BlockReason;
import java.util.UUID;

/**
 * What the user decided about the public page.
 *
 * @param about empty when there is no text
 * @param thingsFirst the things come before the links
 * @param blockReason empty when VeryPlace did not stop the page
 */
public record Profile(
        UUID accountId,
        boolean isOn,
        String about,
        boolean showsPhoto,
        ProfileLayout layout,
        boolean thingsFirst,
        BlockReason blockReason) {

    /** For a user who never changed anything. */
    static Profile empty(UUID accountId) {
        return new Profile(accountId, false, null, true, ProfileLayout.CARDS, false, null);
    }

    public boolean isVisible() {
        return isOn && blockReason == null;
    }

    /** Leaves out the text, because this could appear in the logs. */
    @Override
    public String toString() {
        return "Profile[accountId=%s]".formatted(accountId);
    }
}
