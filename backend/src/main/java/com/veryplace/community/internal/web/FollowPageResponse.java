package com.veryplace.community.internal.web;

import com.veryplace.community.internal.service.FollowPage;
import com.veryplace.community.internal.service.FollowPage.FollowedOrFollower;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

/** @param nextCursor send it back to get the next page. Empty on the last page */
record FollowPageResponse(
        List<FollowPersonResponse> people,
        @Schema(nullable = true) UUID nextCursor) {

    static FollowPageResponse from(FollowPage page) {
        return new FollowPageResponse(
                page.people().stream().map(FollowPersonResponse::from).toList(), page.nextCursor());
    }

    /**
     * @param id only for this one connection
     * @param username empty when this person did not choose one yet
     * @param photoUrl where the photo is. Empty when this person shows none to everybody
     * @param hasProfile the page "/u/username" works for everybody
     * @param isFollowed I follow this person
     */
    record FollowPersonResponse(
            UUID id,
            String name,
            @Schema(nullable = true) String username,
            @Schema(nullable = true) String photoUrl,
            boolean hasProfile,
            boolean isFollowed) {

        static FollowPersonResponse from(FollowedOrFollower person) {
            return new FollowPersonResponse(
                    person.id(),
                    person.name(),
                    person.username(),
                    person.profile() == null ? null : person.profile().photoUrl(),
                    person.profile() != null,
                    person.isFollowed());
        }
    }
}
