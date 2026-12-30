package com.veryplace.collections.internal.web;

import com.veryplace.collections.CoverPattern;
import com.veryplace.collections.internal.persistence.CollectionLook;
import com.veryplace.collections.internal.service.CollectionChanges;
import com.veryplace.common.UserInput;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import java.util.Objects;
import java.util.Optional;

/**
 * A field that the request does not have stays the same.
 *
 * @param description {@code null} removes the description
 * @param showsOwner true shows visitors who shares the collection: the name and the username, and never the email address
 * @param hasSteps true lets everybody tick off the things in the collection, each person alone
 * @param look as a list, or with large pictures
 * @param coverPattern one of our patterns as the cover. {@code null} removes every cover, also an own picture
 */
record UpdateCollectionRequest(
        @Size(min = 1, message = "must not be blank")
        @Size(max = CollectionRules.MAX_NAME, message = CollectionRules.NAME_MESSAGE)
        String name,

        @Schema(nullable = true)
        Optional<@Size(max = CollectionRules.MAX_DESCRIPTION, message = CollectionRules.DESCRIPTION_MESSAGE) String>
                description,

        Boolean showsOwner,
        Boolean hasSteps,
        CollectionLook look,
        @Schema(nullable = true) Optional<CoverPattern> coverPattern) {

    UpdateCollectionRequest {
        // An empty name stays empty here, so the user reads that it is wrong.
        name = name == null ? null : Objects.requireNonNullElse(UserInput.onOneLine(name), "");
        description = description == null ? null : description.map(UserInput::onManyLines);
    }

    CollectionChanges toChanges() {
        return new CollectionChanges(name, description, showsOwner, hasSteps, look, coverPattern);
    }

    /** Leaves out everything, because this could appear in the logs. */
    @Override
    public String toString() {
        return "UpdateCollectionRequest[hidden]";
    }
}
