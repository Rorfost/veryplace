package com.veryplace.profiles;

/**
 * A user with a public profile, as everybody may see this person.
 *
 * @param photoUrl where the photo is, also for somebody without a login. {@code null} when the profile shows none
 */
public record PublicPerson(String username, String name, String photoUrl) {}
