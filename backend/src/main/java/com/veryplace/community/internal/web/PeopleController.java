package com.veryplace.community.internal.web;

import com.veryplace.common.ApiErrors;
import com.veryplace.common.ClientAddress;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.community.internal.service.CommunityLimits;
import com.veryplace.community.internal.service.FollowerNotFoundException;
import com.veryplace.community.internal.service.FollowingNotPossibleException;
import com.veryplace.community.internal.service.PeopleFollowService;
import com.veryplace.profiles.ProfileNotFoundException;
import com.veryplace.profiles.PublicPeople;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Follow people with a public profile. */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class PeopleController {

    private final PeopleFollowService follows;
    private final PublicPeople people;
    private final CommunityLimits limits;

    @Operation(
            summary = "Show how many people follow a person",
            description = "Needs no login. Only for a public profile. Nobody sees here who these people are.")
    @ApiErrors({ProfileNotFoundException.class, TooManyRequestsException.class})
    @GetMapping("/profiles/{username}/community")
    PersonNumbersResponse showPersonNumbers(
            @AuthenticationPrincipal UUID accountId, @PathVariable String username, HttpServletRequest request) {
        return PersonNumbersResponse.from(
                follows.count(people.findAccount(username, ClientAddress.of(request)), accountId));
    }

    @Operation(
            summary = "Follow a person",
            description =
                    "New public collections of this person are then in my list. The person can see my name and my username in the"
                            + " own list of followers.")
    @ApiErrors({ProfileNotFoundException.class, FollowingNotPossibleException.class, TooManyRequestsException.class})
    @PutMapping("/profiles/{username}/follow")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void followPerson(
            @AuthenticationPrincipal UUID accountId, @PathVariable String username, HttpServletRequest request) {
        limits.checkChange(accountId);
        follows.follow(accountId, people.findAccount(username, ClientAddress.of(request)));
    }

    @Operation(summary = "Stop following a person", description = "Does nothing when I do not follow this person.")
    @ApiErrors({ProfileNotFoundException.class, TooManyRequestsException.class})
    @DeleteMapping("/profiles/{username}/follow")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void stopFollowingPerson(
            @AuthenticationPrincipal UUID accountId, @PathVariable String username, HttpServletRequest request) {
        limits.checkChange(accountId);
        follows.stop(accountId, people.findAccount(username, ClientAddress.of(request)));
    }

    @Operation(summary = "Show who follows me", description = "The newest is first. Only I can see this list.")
    @GetMapping("/my-followers")
    FollowPageResponse showMyFollowers(
            @AuthenticationPrincipal UUID accountId,
            @Parameter(description = "The \"nextCursor\" of the page before. Leave it out for the first page.")
                    @RequestParam(required = false)
                    UUID cursor) {
        return FollowPageResponse.from(follows.findFollowers(accountId, cursor));
    }

    @Operation(
            summary = "Remove somebody who follows me",
            description = "We do not tell this person. They could follow me again.")
    @ApiErrors(FollowerNotFoundException.class)
    @DeleteMapping("/my-followers/{followerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeFollower(@AuthenticationPrincipal UUID accountId, @PathVariable UUID followerId) {
        follows.removeFollower(accountId, followerId);
    }

    @Operation(summary = "Show who I follow", description = "The newest is first. Only I can see this list.")
    @GetMapping("/followed-people")
    FollowPageResponse showFollowedPeople(
            @AuthenticationPrincipal UUID accountId,
            @Parameter(description = "The \"nextCursor\" of the page before. Leave it out for the first page.")
                    @RequestParam(required = false)
                    UUID cursor) {
        return FollowPageResponse.from(follows.findFollowed(accountId, cursor));
    }
}
