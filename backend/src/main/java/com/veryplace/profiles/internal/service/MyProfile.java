package com.veryplace.profiles.internal.service;

import com.veryplace.profiles.internal.persistence.Profile;
import com.veryplace.profiles.internal.persistence.ProfileLink;
import java.util.List;

/** The page as its owner sees it, also when it is off. */
public record MyProfile(Profile profile, List<ProfileLink> links, List<ShownThing> things) {}
