package com.veryplace.sharing;

import java.time.Instant;
import java.util.UUID;

/**
 * Something that a user shares, the way its owner sees it. Never show this to a visitor.
 *
 * @param id keep it together with the content
 * @param path the public link without the domain, such as "/s/k7m2xq9r" or "/s/raj/my-guide"
 * @param codePath the link with the code, such as "/s/k7m2xq9r". It works forever, also after the user changes the name
 * @param name the end of the link that the user chose. Empty when the link has only a code
 * @param status when several things stop the item, only the one that counts first
 * @param blockReason empty when VeryPlace did not block it
 * @param opensAt nobody can open it before this time. Empty when it works at once
 * @param expiresAt empty when it has no end
 * @param maxOpens empty when there is no limit
 * @param visitorsCanEdit true when everybody can edit who has the link and a login
 * @param label how the owner calls this link, such as "For my class". Empty for none
 * @param contentId what it opens, such as a note. Empty for a kind that exists only with its link
 */
public record SharedItem(
        UUID id,
        String path,
        String codePath,
        String name,
        SharedItemStatus status,
        BlockReason blockReason,
        Instant opensAt,
        Instant expiresAt,
        boolean hasPassword,
        Integer maxOpens,
        long openCount,
        boolean visitorsCanEdit,
        Instant createdAt,
        LinkRole role,
        String label,
        UUID contentId) {

    /** Everybody can open it now and only look, with no password, no end and no limit. */
    public boolean isForEverybody() {
        return status == SharedItemStatus.ACTIVE
                && !hasPassword
                && expiresAt == null
                && maxOpens == null
                && !visitorsCanEdit;
    }
}
