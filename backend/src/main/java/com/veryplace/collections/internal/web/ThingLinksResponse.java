package com.veryplace.collections.internal.web;

import com.veryplace.sharing.LinkRole;
import com.veryplace.sharing.ShareLink;
import com.veryplace.sharing.ShareResponse;
import com.veryplace.sharing.SharingService;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/**
 * All links to one of my things.
 *
 * @param links the one in the share box is first
 * @param maxLinks how many one thing can have
 */
record ThingLinksResponse(List<ThingLinkResponse> links, int maxLinks) {

    static ThingLinksResponse from(List<ShareLink> links) {
        return new ThingLinksResponse(
                links.stream().map(ThingLinkResponse::from).toList(), SharingService.MAX_LINKS);
    }

    /**
     * @param role MAIN is the one in the share box, EXTRA is one more, and COLLECT lets people add things
     * @param label how I call it. Nobody else sees it
     * @param share the address and the rules
     */
    record ThingLinkResponse(
            UUID id, LinkRole role, @Schema(nullable = true) String label, ShareResponse share) {

        static ThingLinkResponse from(ShareLink link) {
            return new ThingLinkResponse(
                    link.item().id(), link.item().role(), link.item().label(), ShareResponse.from(link));
        }
    }
}
