package com.veryplace.profiles.internal.web;

import com.veryplace.common.UserInput;
import com.veryplace.profiles.internal.persistence.ProfileLayout;
import com.veryplace.profiles.internal.service.ProfileChanges;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import java.util.Optional;

/**
 * A field that the request does not have stays the same.
 *
 * @param isOn true shows the page to everybody
 * @param about {@code null} removes the text
 * @param layout how the page shows the things
 * @param thingsFirst true shows the things before the links
 */
record UpdateProfileRequest(
        Boolean isOn,

        @Schema(nullable = true) Optional<@Size(max = 300, message = "can have up to 300 characters") String> about,

        Boolean showsPhoto,
        ProfileLayout layout,
        Boolean thingsFirst) {

    UpdateProfileRequest {
        about = about == null ? null : about.map(UserInput::onManyLines);
    }

    ProfileChanges toChanges() {
        return new ProfileChanges(isOn, about, showsPhoto, layout, thingsFirst);
    }

    /** Leaves out the text, because this could appear in the logs. */
    @Override
    public String toString() {
        return "UpdateProfileRequest[hidden]";
    }
}
