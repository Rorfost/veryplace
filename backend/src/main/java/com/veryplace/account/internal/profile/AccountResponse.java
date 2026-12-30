package com.veryplace.account.internal.profile;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/**
 * @param username empty until the user chooses one
 * @param hasPassword false for people who only log in with Google
 * @param photoUrl where the profile photo is. Empty when the user has none
 * @param photosEnabled false when no storage service is connected, so the user cannot add a photo
 * @param hasGooglePhoto true after a login with Google, when the user can use the photo from there
 * @param isAdmin true only for our team. It shows the way to the admin area, but opens nothing
 * @param isDeveloper the user turned the developer mode on. The admin always has it
 */
record AccountResponse(
        UUID id,
        String name,
        String email,
        @Schema(nullable = true) String username,
        boolean hasPassword,
        @Schema(nullable = true) String photoUrl,
        boolean photosEnabled,
        boolean hasGooglePhoto,
        boolean isAdmin,
        boolean isDeveloper) {}
