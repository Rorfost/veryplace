package com.veryplace.votes.internal.web;

import com.veryplace.access.Right;
import com.veryplace.access.RightTooLowException;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.OpenCollection;
import com.veryplace.collections.OpenCollections;
import com.veryplace.common.ApiErrors;
import com.veryplace.common.TooManyRequestsException;
import com.veryplace.votes.internal.service.InvalidVoteException;
import com.veryplace.votes.internal.service.InvalidVoteRulesException;
import com.veryplace.votes.internal.service.NotMyVoteException;
import com.veryplace.votes.internal.service.ReminderNotPossibleException;
import com.veryplace.votes.internal.service.TooManyVotersException;
import com.veryplace.votes.internal.service.TooManyVotesException;
import com.veryplace.votes.internal.service.VoteAnswerNotPossibleException;
import com.veryplace.votes.internal.service.VoteEndedException;
import com.veryplace.votes.internal.service.VoteLimits;
import com.veryplace.votes.internal.service.VoteNamesStayHiddenException;
import com.veryplace.votes.internal.service.VoteNotFoundException;
import com.veryplace.votes.internal.service.VoteNotPossibleException;
import com.veryplace.votes.internal.service.VoteService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Votes in my collections, and in the ones that somebody shared with me. */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class VoteController {

    private final VoteService votes;
    private final OpenCollections collections;
    private final VoteLimits limits;

    @Operation(summary = "Show the votes in a collection", description = "The newest is first.")
    @ApiErrors(CollectionNotFoundException.class)
    @GetMapping("/collections/{collectionId}/votes")
    VotesResponse showVotes(@AuthenticationPrincipal UUID accountId, @PathVariable UUID collectionId) {
        return VotesResponse.from(votes.findAll(collections.open(accountId, collectionId, Right.VIEW)));
    }

    @Operation(
            summary = "Start a vote",
            description = "For the owner and the people who can edit. A collection can have up to 20 votes.")
    @ApiErrors({
        CollectionNotFoundException.class,
        RightTooLowException.class,
        InvalidVoteRulesException.class,
        TooManyVotesException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/collections/{collectionId}/votes")
    @ResponseStatus(HttpStatus.CREATED)
    VoteResponse startVote(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID collectionId,
            @Valid @RequestBody NewVoteRequest request) {
        limits.check(accountId);

        return VoteResponse.from(votes.start(collections.open(accountId, collectionId, Right.EDIT), request.toVote()));
    }

    @Operation(summary = "Show one vote", description = "With everything that this person may know about it now.")
    @ApiErrors(VoteNotFoundException.class)
    @GetMapping("/votes/{voteId}")
    VoteResponse showVote(@AuthenticationPrincipal UUID accountId, @PathVariable UUID voteId) {
        return VoteResponse.from(votes.findOne(open(accountId, voteId), voteId));
    }

    @Operation(
            summary = "Change the question and the rules of an open vote",
            description = "A vote with names can become one without names, but never the other way.")
    @ApiErrors({
        VoteNotFoundException.class,
        NotMyVoteException.class,
        VoteEndedException.class,
        VoteNamesStayHiddenException.class,
        InvalidVoteRulesException.class,
        TooManyRequestsException.class
    })
    @PutMapping("/votes/{voteId}")
    VoteResponse changeVote(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID voteId,
            @Valid @RequestBody VoteRulesRequest request) {
        limits.check(accountId);

        return VoteResponse.from(votes.change(open(accountId, voteId), voteId, request.toRules()));
    }

    @Operation(
            summary = "Vote",
            description = "Everybody has one vote and can change it until the end. The new one takes the place of the"
                    + " one before.")
    @ApiErrors({
        VoteNotFoundException.class,
        VoteEndedException.class,
        VoteNotPossibleException.class,
        InvalidVoteException.class,
        TooManyVotersException.class,
        TooManyRequestsException.class
    })
    @PutMapping("/votes/{voteId}/my-vote")
    VoteResponse vote(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID voteId,
            @Valid @RequestBody MyVoteRequest request) {
        limits.check(accountId);

        return VoteResponse.from(votes.vote(open(accountId, voteId), voteId, request.toChoices()));
    }

    @Operation(
            summary = "Add an answer to a question",
            description = "Until the vote ends. People who do not manage it need a vote that lets them add answers.")
    @ApiErrors({
        VoteNotFoundException.class,
        VoteEndedException.class,
        VoteNotPossibleException.class,
        VoteAnswerNotPossibleException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/votes/{voteId}/answers")
    @ResponseStatus(HttpStatus.CREATED)
    VoteResponse addVoteAnswer(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID voteId,
            @Valid @RequestBody NewAnswerRequest request) {
        limits.check(accountId);

        return VoteResponse.from(votes.addAnswer(open(accountId, voteId), voteId, request.toAnswer()));
    }

    @Operation(summary = "Delete an answer of a question", description = "What people said about it goes too.")
    @ApiErrors({VoteNotFoundException.class, NotMyVoteException.class, VoteEndedException.class})
    @DeleteMapping("/votes/{voteId}/answers/{answerId}")
    VoteResponse deleteVoteAnswer(
            @AuthenticationPrincipal UUID accountId, @PathVariable UUID voteId, @PathVariable UUID answerId) {
        return VoteResponse.from(votes.deleteAnswer(open(accountId, voteId), voteId, answerId));
    }

    @Operation(
            summary = "End a vote now",
            description = "Without names, we delete who chose what and keep only the numbers. So nobody can open it"
                    + " again.")
    @ApiErrors({
        VoteNotFoundException.class,
        NotMyVoteException.class,
        VoteEndedException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/votes/{voteId}/end")
    VoteResponse endVote(@AuthenticationPrincipal UUID accountId, @PathVariable UUID voteId) {
        limits.check(accountId);

        return VoteResponse.from(votes.end(open(accountId, voteId), voteId));
    }

    @Operation(
            summary = "Open a vote with names again",
            description = "People can vote and change their vote again. A vote without names stays closed.")
    @ApiErrors({
        VoteNotFoundException.class,
        NotMyVoteException.class,
        VoteNamesStayHiddenException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/votes/{voteId}/reopen")
    VoteResponse reopenVote(@AuthenticationPrincipal UUID accountId, @PathVariable UUID voteId) {
        limits.check(accountId);

        return VoteResponse.from(votes.reopen(open(accountId, voteId), voteId));
    }

    @Operation(
            summary = "Decide",
            description = "Marks one answer as chosen. It can be another one than the one with the most votes.")
    @ApiErrors({
        VoteNotFoundException.class,
        NotMyVoteException.class,
        InvalidVoteException.class,
        TooManyRequestsException.class
    })
    @PutMapping("/votes/{voteId}/chosen")
    VoteResponse chooseVoteAnswer(
            @AuthenticationPrincipal UUID accountId,
            @PathVariable UUID voteId,
            @Valid @RequestBody ChosenAnswerRequest request) {
        limits.check(accountId);

        return VoteResponse.from(votes.choose(open(accountId, voteId), voteId, request.answerId()));
    }

    @Operation(
            summary = "Remind everybody who did not vote yet",
            description = "Works once for each vote, and only with names. The people in the list get an email.")
    @ApiErrors({
        VoteNotFoundException.class,
        NotMyVoteException.class,
        ReminderNotPossibleException.class,
        TooManyRequestsException.class
    })
    @PostMapping("/votes/{voteId}/reminders")
    VoteResponse remindVoters(@AuthenticationPrincipal UUID accountId, @PathVariable UUID voteId) {
        limits.check(accountId);

        return VoteResponse.from(votes.remind(open(accountId, voteId), voteId));
    }

    @Operation(summary = "Delete a vote", description = "It goes to the trash of the owner for 30 days.")
    @ApiErrors({VoteNotFoundException.class, NotMyVoteException.class})
    @DeleteMapping("/votes/{voteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteVote(@AuthenticationPrincipal UUID accountId, @PathVariable UUID voteId) {
        votes.moveToTrash(open(accountId, voteId), voteId);
    }

    @Operation(summary = "Restore a deleted vote", description = "Only for the owner of the collection.")
    @ApiErrors({VoteNotFoundException.class, TooManyRequestsException.class})
    @PostMapping("/votes/{voteId}/restore")
    RestoredVoteResponse restoreVote(@AuthenticationPrincipal UUID accountId, @PathVariable UUID voteId) {
        limits.check(accountId);

        return new RestoredVoteResponse(votes.restore(accountId, voteId));
    }

    /** @param collectionId where the vote is */
    record RestoredVoteResponse(UUID collectionId) {}

    private OpenCollection open(UUID accountId, UUID voteId) {
        return votes.openCollectionOf(accountId, voteId);
    }
}
