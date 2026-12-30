package com.veryplace.profiles.internal.web;

import com.veryplace.profiles.internal.persistence.ProfileLink;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * @param url a website, or "mailto:" with an email address
 * @param label empty when the page shows the name of the website
 */
record ProfileLinkResponse(
        String url, @Schema(nullable = true) String label) {

    static ProfileLinkResponse from(ProfileLink link) {
        return new ProfileLinkResponse(link.url(), link.label());
    }
}
