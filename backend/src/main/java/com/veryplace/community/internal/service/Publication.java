package com.veryplace.community.internal.service;

import com.veryplace.community.internal.persistence.ReactionNumbers;
import java.util.List;

/**
 * Says to the owner if everybody can find a collection, and why not.
 *
 * @param isPublished the owner wants it on Discover
 * @param missing what must change first. While something is missing, a published collection is hidden
 */
public record Publication(boolean isPublished, List<Missing> missing, ReactionNumbers numbers) {

    public enum Missing {
        /** The profile of the owner is not public, so there is no author to show. */
        PROFILE,
        /** There is no link, or it has a rule such as a password, an end or "Can edit". */
        LINK
    }
}
