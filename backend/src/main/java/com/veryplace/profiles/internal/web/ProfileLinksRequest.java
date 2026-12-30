package com.veryplace.profiles.internal.web;

import com.veryplace.common.UserInput;
import com.veryplace.profiles.internal.persistence.ProfileLink;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** All links in their new order. */
record ProfileLinksRequest(
        @NotNull @Size(max = 10, message = "can have up to 10 links")
        List<@NotNull @Valid LinkRequest> links) {

    List<ProfileLink> toLinks() {
        return links.stream()
                .map(link -> new ProfileLink(link.url(), link.label()))
                .toList();
    }

    /** @param label without it, the page shows the name of the website */
    record LinkRequest(
            @Schema(description = "A website or an email address.", example = "github.com/raj")
            @NotBlank
            @Size(max = 500, message = "can have up to 500 characters")
            String url,

            @Size(max = 40, message = "can have up to 40 characters")
            String label) {

        LinkRequest {
            url = UserInput.onOneLine(url);
            label = UserInput.onOneLine(label);
        }
    }

    /** Leaves out everything, because this could appear in the logs. */
    @Override
    public String toString() {
        return "ProfileLinksRequest[hidden]";
    }
}
