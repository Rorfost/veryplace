package com.veryplace.collections.internal.web;

import com.veryplace.common.UserInput;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * A field that the request does not have stays the same.
 *
 * @param afterSectionId moves the section with its things right behind this one. {@code null} makes it the first section
 */
record UpdateSectionRequest(
        @Size(min = 1, message = "must not be blank")
        @Size(max = CollectionRules.MAX_NAME, message = CollectionRules.NAME_MESSAGE)
        String title,

        @Schema(nullable = true) Optional<UUID> afterSectionId) {

    UpdateSectionRequest {
        // An empty title stays empty here, so the user reads that it is wrong.
        title = title == null ? null : Objects.requireNonNullElse(UserInput.onOneLine(title), "");
    }

    /** Leaves out the title, because this could appear in the logs. */
    @Override
    public String toString() {
        return "UpdateSectionRequest[hidden]";
    }
}
