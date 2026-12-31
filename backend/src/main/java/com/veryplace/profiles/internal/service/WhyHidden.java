package com.veryplace.profiles.internal.service;

import com.veryplace.sharing.SharedItem;
import com.veryplace.sharing.SharedItemStatus;

/** Why visitors do not see a thing that the user put on the page. Only the user reads it. */
public enum WhyHidden {
    /** The user turned the link off. */
    LINK_OFF,

    /** The link has a password, an end date or a limit. */
    PROTECTED,

    /** VeryPlace stopped the link. */
    STOPPED;

    /** {@code null} when everybody can open the link, now and later. */
    static WhyHidden of(SharedItem link) {
        if (link.status() == SharedItemStatus.BLOCKED) {
            return STOPPED;
        }

        if (link.hasPassword() || link.expiresAt() != null || link.maxOpens() != null) {
            return PROTECTED;
        }

        return link.status() == SharedItemStatus.ACTIVE ? null : LINK_OFF;
    }
}
