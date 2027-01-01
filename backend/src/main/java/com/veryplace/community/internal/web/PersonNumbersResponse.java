package com.veryplace.community.internal.web;

import com.veryplace.community.internal.service.PersonNumbers;

/**
 * @param collections how many public collections this person has
 * @param following how many people this person follows
 * @param isFollowed I follow this person. Always false without a login
 * @param isMe this is my own profile
 */
record PersonNumbersResponse(int collections, int followers, int following, boolean isFollowed, boolean isMe) {

    static PersonNumbersResponse from(PersonNumbers numbers) {
        return new PersonNumbersResponse(
                numbers.collections(), numbers.followers(), numbers.following(), numbers.isFollowed(), numbers.isMe());
    }
}
