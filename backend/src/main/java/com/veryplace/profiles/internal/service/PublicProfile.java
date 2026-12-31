package com.veryplace.profiles.internal.service;

import com.veryplace.profiles.internal.persistence.Profile;
import com.veryplace.profiles.internal.persistence.ProfileLink;
import java.util.List;
import java.util.UUID;

/**
 * The page as everybody sees it.
 *
 * @param username the current one, also when the visitor came with an old one
 * @param photoId empty when the user has no photo or does not show it
 */
public record PublicProfile(
        String username,
        String name,
        UUID photoId,
        Profile profile,
        List<ProfileLink> links,
        List<ShownThing> things) {}
