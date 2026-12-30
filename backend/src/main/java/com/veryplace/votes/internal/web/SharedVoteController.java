package com.veryplace.votes.internal.web;

import com.veryplace.collections.OpenCollections;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.sharing.errors.SharedItemBlockedException;
import com.veryplace.sharing.errors.SharedItemExpiredException;
import com.veryplace.sharing.errors.SharedItemNotOpenYetException;
import com.veryplace.sharing.errors.SharedItemTurnedOffException;
import com.veryplace.sharing.errors.VisitEndedException;
import com.veryplace.votes.internal.service.InvalidVoteException;
import com.veryplace.votes.internal.service.TooManyVotersException;
import com.veryplace.votes.internal.service.VoteAnswerNotPossibleException;
import com.veryplace.votes.internal.service.VoteEndedException;
import com.veryplace.votes.internal.service.VoteLimits;
import com.veryplace.votes.internal.service.VoteNotFoundException;
import com.veryplace.votes.internal.service.VoteNotPossibleException;
import com.veryplace.votes.internal.service.VoteService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Votes for somebody who opened a collection with its link. Everybody can look, but a vote needs a login. So one person has
 * one vote.
 */
@RestController
@RequestMapping("/api/v1/shared-collection")
@RequiredArgsConstructor
class SharedVoteController {

    /** In a header and not in the address, because many servers write every address into a log. */
    private static final String VISIT_KEY = "X-Visit-Key";

    private final VoteService votes;
    private final OpenCollections collections;
    private final VoteLimits limits;

    @Operation(
            summary = "Show the votes in the collection that I opened",
            description = "Needs no login, but the key that came from opening the link.")
    @ApiErrors({
        VisitEndedException.class,
        SharedItemBlockedException.class,
        SharedItemTurnedOffException.class,
        SharedItemNotOpenYetException.class,
        SharedItemExpiredException.class,
        TooManyRequestsException.class
    })
    @GetMapping("/votes")
    VotesResponse showSharedVotes(@AuthenticationPrincipal UUID accountId, @RequestHeader(VISIT_KEY) String visitKey) {
        return VotesResponse.from(votes.findAll(collections.visit(visitKey, accountId)));
    }

    @Operation(
            summary = "Vote in the collection that I opened",
            description = "Needs a login. Nobody can vote twice, also not with a second browser.")
    @ApiErrors({
        VisitEndedException.class,
        SharedItemTurnedOffException.class,
        VoteNotFoundException.class,
        VoteEndedException.class,
        VoteNotPossibleException.class,
        InvalidVoteException.class,
        TooManyVotersException.class,
        TooManyRequestsException.class
    })
    @PutMapping("/my-vote")
    VoteResponse voteAsVisitor(
            @AuthenticationPrincipal UUID accountId,
            @RequestHeader(VISIT_KEY) String visitKey,
            @Valid @RequestBody SharedVoteRequest request) {
        limits.check(accountId);

        return VoteResponse.from(votes.vote(
                collections.visit(visitKey, accountId),
                request.voteId(),
                request.vote().toChoices()));
    }

    @Operation(summary = "Add an answer to a question in the collection that I opened", description = "Needs a login.")
    @ApiErrors({
        VisitEndedException.class,
        SharedItemTurnedOffException.class,
        VoteNotFoundException.class,
        VoteEndedException.class,
        VoteNotPossibleException.class,
        VoteAnswerNotPossibleException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/vote-answers")
    @ResponseStatus(HttpStatus.CREATED)
    VoteResponse addVoteAnswerAsVisitor(
            @AuthenticationPrincipal UUID accountId,
            @RequestHeader(VISIT_KEY) String visitKey,
            @Valid @RequestBody SharedAnswerRequest request) {
        limits.check(accountId);

        return VoteResponse.from(votes.addAnswer(
                collections.visit(visitKey, accountId),
                request.voteId(),
                request.answer().toAnswer()));
    }
}
