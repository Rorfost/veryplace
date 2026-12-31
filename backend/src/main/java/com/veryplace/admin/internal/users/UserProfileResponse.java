package com.veryplace.admin.internal.users;

import com.veryplace.profiles.ProfileState;
import com.veryplace.sharing.BlockReason;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What everybody can see of a user. A private profile stays private for the admin too.
 *
 * @param isPublic everybody can open the profile now
 * @param photoUrl only when the profile is public and shows a photo
 * @param blockReason empty when VeryPlace did not stop the profile
 */
record UserProfileResponse(
        boolean isPublic,
        @Schema(nullable = true) String photoUrl,
        @Schema(nullable = true) BlockReason blockReason) {

    static UserProfileResponse from(ProfileState profile, String photoUrl) {
        return new UserProfileResponse(profile.isPublic(), photoUrl, profile.blockReason());
    }
}
