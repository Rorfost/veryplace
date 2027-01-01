package com.veryplace.community.internal.service;

import com.veryplace.profiles.PublicPerson;
import java.util.List;
import java.util.UUID;

/**
 * Followers, or the people who somebody follows. The newest is first.
 *
 * @param nextCursor send it back to get the next page. {@code null} on the last page
 */
public record FollowPage(List<FollowedOrFollower> people, UUID nextCursor) {

    /**
     * @param id only for this one connection. It is not the ID of an account
     * @param name {@code null} when the account does not work now
     * @param profile {@code null} when the profile of this person is not public
     * @param isFollowed the reader follows this person
     */
    public record FollowedOrFollower(UUID id, String name, String username, PublicPerson profile, boolean isFollowed) {}
}
