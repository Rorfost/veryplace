package com.veryplace.profiles.internal.service;

import com.veryplace.profiles.internal.persistence.Profile;
import com.veryplace.profiles.internal.persistence.ProfileLayout;
import java.util.Objects;
import java.util.Optional;

/**
 * What a user changes. {@code null} leaves a value as it is.
 *
 * @param about empty removes the text
 */
public record ProfileChanges(
        Boolean isOn, Optional<String> about, Boolean showsPhoto, ProfileLayout layout, Boolean thingsFirst) {

    Profile applyTo(Profile profile) {
        return new Profile(
                profile.accountId(),
                Objects.requireNonNullElse(isOn, profile.isOn()),
                about == null ? profile.about() : about.orElse(null),
                Objects.requireNonNullElse(showsPhoto, profile.showsPhoto()),
                Objects.requireNonNullElse(layout, profile.layout()),
                Objects.requireNonNullElse(thingsFirst, profile.thingsFirst()),
                profile.blockReason());
    }

    /** Leaves out the text, because this could appear in the logs. */
    @Override
    public String toString() {
        return "ProfileChanges[hidden]";
    }
}
