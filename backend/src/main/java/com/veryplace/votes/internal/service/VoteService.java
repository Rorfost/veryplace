package com.veryplace.votes.internal.service;

import com.veryplace.access.Right;
import com.veryplace.collections.CollectionNotFoundException;
import com.veryplace.collections.OpenCollection;
import com.veryplace.collections.OpenCollections;
import com.veryplace.trash.TrashTime;
import com.veryplace.votes.internal.persistence.Ballot;
import com.veryplace.votes.internal.persistence.Choice;
import com.veryplace.votes.internal.persistence.Vote;
import com.veryplace.votes.internal.persistence.VoteAbout;
import com.veryplace.votes.internal.persistence.VoteAnswer;
import com.veryplace.votes.internal.persistence.VoteRepository;
import com.veryplace.votes.internal.persistence.VoteRules;
import com.veryplace.votes.internal.persistence.VoteWay;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Starts, changes and ends votes, and counts what people say.
 *
 * <p>Everybody who can open the collection comes in with an {@link OpenCollection}: the owner and the people in the list by
 * its ID, and visitors with their link.
 */
@Service
@RequiredArgsConstructor
public class VoteService {

    public static final int MAX_ANSWERS = 30;
    static final int MAX_VOTERS = 500;
    static final int MAX_VOTES = 20;

    private final VoteRepository votes;
    private final VoteViews views;
    private final OpenCollections collections;

    @Transactional(readOnly = true)
    public List<VoteView> findAll(OpenCollection collection) {
        return views.describe(collection, votes.findIn(collection.id()));
    }

    @Transactional(readOnly = true)
    public VoteView findOne(OpenCollection collection, UUID voteId) {
        return describe(collection, voteId);
    }

    /** For a user who knows only the vote. Everything else about it needs this first. */
    public OpenCollection openCollectionOf(UUID accountId, UUID voteId) {
        Vote vote = votes.find(voteId).orElseThrow(VoteNotFoundException::new);

        try {
            return collections.open(accountId, vote.collectionId(), Right.VIEW);
        } catch (CollectionNotFoundException _) {
            // The ID of a vote must not say that a collection exists.
            throw new VoteNotFoundException();
        }
    }

    @Transactional
    public VoteView start(OpenCollection collection, NewVote vote) {
        collection.right().mustInclude(Right.EDIT);

        if (votes.countIn(collection.id()) >= MAX_VOTES) {
            throw new TooManyVotesException();
        }

        check(collection, vote);
        UUID voteId = votes.add(
                collection.ownerId(),
                collection.id(),
                collection.isOwner() ? null : collection.accountId(),
                vote.about(),
                vote.sectionId(),
                vote.way(),
                vote.way() == VoteWay.CHOOSE ? vote.maxChoices() : 1,
                vote.rules());
        vote.answers().forEach(answer -> votes.addAnswer(voteId, answer.text(), answer.day(), null));

        return describe(collection, voteId);
    }

    private void check(OpenCollection collection, NewVote vote) {
        checkEnd(vote.rules().endsAt());
        boolean hasRightAnswers = vote.about() == VoteAbout.THINGS
                ? vote.answers().isEmpty() && !vote.rules().peopleAddAnswers()
                : vote.answers().size() <= MAX_ANSWERS
                        && (vote.answers().size() >= 2 || vote.rules().peopleAddAnswers());
        boolean hasRightSection = vote.sectionId() == null
                || (vote.about() == VoteAbout.THINGS && collections.hasSection(collection.id(), vote.sectionId()));

        if (!hasRightAnswers || !hasRightSection) {
            throw new InvalidVoteRulesException();
        }
    }

    private static void checkEnd(Instant endsAt) {
        if (endsAt != null && !endsAt.isAfter(Instant.now())) {
            throw new InvalidVoteRulesException();
        }
    }

    /** The names can only go away, because people voted with the promise that nobody sees them. */
    @Transactional
    public VoteView change(OpenCollection collection, UUID voteId, VoteRules rules) {
        Vote vote = findToManage(collection, voteId);
        refuseEnded(vote);

        if (rules.showsNames() && !vote.showsNames()) {
            throw new VoteNamesStayHiddenException();
        }

        if (!Objects.equals(rules.endsAt(), vote.endsAt())) {
            checkEnd(rules.endsAt());
        }

        votes.changeRules(voteId, rules);

        return describe(collection, voteId);
    }

    /**
     * What this person says now. It takes the place of the vote before.
     *
     * @param choices empty takes the vote back
     */
    @Transactional
    public VoteView vote(OpenCollection collection, UUID voteId, Map<UUID, Choice> choices) {
        Vote vote = findToVote(collection, voteId);
        checkChoices(vote, choices);

        if (choices.isEmpty()) {
            votes.deleteBallots(voteId, List.of(collection.accountId()));
            return describe(collection, voteId);
        }

        List<Ballot> before = votes.findBallots(List.of(voteId));
        boolean isNew = before.stream().noneMatch(ballot -> ballot.accountId().equals(collection.accountId()));

        if (isNew && before.size() >= MAX_VOTERS) {
            throw new TooManyVotersException();
        }

        votes.saveBallot(new Ballot(voteId, collection.accountId(), collection.linkId(), choices));

        return describe(collection, voteId);
    }

    private void checkChoices(Vote vote, Map<UUID, Choice> choices) {
        Set<UUID> possible =
                views.findAnswers(vote).stream().map(VoteAnswer::id).collect(Collectors.toSet());
        boolean isTooMuch = vote.way() == VoteWay.CHOOSE && choices.size() > vote.maxChoices();
        boolean isWrongWay = vote.way() != VoteWay.YES_MAYBE_NO
                && choices.values().stream().anyMatch(choice -> choice != Choice.YES);

        if (!possible.containsAll(choices.keySet()) || isTooMuch || isWrongWay) {
            throw new InvalidVoteException();
        }
    }

    @Transactional
    public VoteView addAnswer(OpenCollection collection, UUID voteId, NewAnswer answer) {
        Vote vote = findInAndLock(collection, voteId);
        boolean isManager = VoteViews.canManage(collection, vote);

        if (!isManager) {
            refuseNotAllowed(collection, vote);
        }

        refuseEnded(vote);

        if (vote.about() != VoteAbout.ANSWERS
                || (!isManager && !vote.peopleAddAnswers())
                || views.findAnswers(vote).size() >= MAX_ANSWERS
                || !votes.addAnswer(voteId, answer.text(), answer.day(), isManager ? null : collection.accountId())) {
            throw new VoteAnswerNotPossibleException();
        }

        return describe(collection, voteId);
    }

    /** What people said about it goes too. */
    @Transactional
    public VoteView deleteAnswer(OpenCollection collection, UUID voteId, UUID answerId) {
        refuseEnded(findToManage(collection, voteId));
        votes.deleteAnswer(voteId, answerId);

        return describe(collection, voteId);
    }

    @Transactional
    public VoteView end(OpenCollection collection, UUID voteId) {
        Vote vote = findToManage(collection, voteId);
        refuseEnded(vote);
        end(vote, !collection.isOwner());

        return describe(collection, voteId);
    }

    /** For a vote whose time is over. */
    @Transactional
    public void endInTime(UUID voteId) {
        votes.findAndLock(voteId)
                .filter(vote -> vote.endedAt() == null && vote.isEnded())
                .ifPresent(vote -> end(vote, true));
    }

    private void end(Vote vote, boolean tellsOwner) {
        List<Ballot> counting = views.findCounting(vote);

        if (vote.showsNames()) {
            Set<UUID> kept = counting.stream().map(Ballot::accountId).collect(Collectors.toSet());
            votes.deleteBallots(
                    vote.id(),
                    votes.findBallots(List.of(vote.id())).stream()
                            .map(Ballot::accountId)
                            .filter(accountId -> !kept.contains(accountId))
                            .toList());
        }

        votes.end(vote.id(), tellsOwner);

        if (!vote.showsNames()) {
            votes.keepOnlyNumbers(vote.id(), VoteViews.count(counting), counting.size());
        }
    }

    @Transactional
    public VoteView reopen(OpenCollection collection, UUID voteId) {
        Vote vote = findToManage(collection, voteId);

        if (vote.isFinal()) {
            throw new VoteNamesStayHiddenException();
        }

        votes.reopen(voteId);

        return describe(collection, voteId);
    }

    /**
     * The decision. It can be another answer than the one with the most votes.
     *
     * @param answerId {@code null} for no decision
     */
    @Transactional
    public VoteView choose(OpenCollection collection, UUID voteId, UUID answerId) {
        Vote vote = findToManage(collection, voteId);

        if (answerId != null
                && views.findAnswers(vote).stream()
                        .noneMatch(answer -> answer.id().equals(answerId))) {
            throw new InvalidVoteException();
        }

        votes.choose(voteId, answerId);

        return describe(collection, voteId);
    }

    /** One email to everybody in the list who did not vote yet. A job sends them. */
    @Transactional
    public VoteView remind(OpenCollection collection, UUID voteId) {
        Vote vote = findToManage(collection, voteId);

        if (!vote.showsNames() || vote.isEnded() || vote.remindedAt() != null) {
            throw new ReminderNotPossibleException();
        }

        votes.askForReminders(voteId);

        return describe(collection, voteId);
    }

    @Transactional
    public void moveToTrash(OpenCollection collection, UUID voteId) {
        findToManage(collection, voteId);
        votes.moveToTrash(voteId);
    }

    /** Only for the owner of the collection. Returns the ID of the collection. */
    @Transactional
    public UUID restore(UUID ownerId, UUID voteId) {
        return votes.restore(ownerId, voteId, TrashTime.oldestDeletion()).orElseThrow(VoteNotFoundException::new);
    }

    private VoteView describe(OpenCollection collection, UUID voteId) {
        return views.describe(collection, List.of(votes.find(voteId).orElseThrow(VoteNotFoundException::new)))
                .getFirst();
    }

    private Vote findToVote(OpenCollection collection, UUID voteId) {
        Vote vote = findInAndLock(collection, voteId);
        refuseEnded(vote);
        refuseNotAllowed(collection, vote);

        return vote;
    }

    private Vote findToManage(OpenCollection collection, UUID voteId) {
        Vote vote = findInAndLock(collection, voteId);

        if (!VoteViews.canManage(collection, vote)) {
            throw new NotMyVoteException();
        }

        return vote;
    }

    private Vote findInAndLock(OpenCollection collection, UUID voteId) {
        return votes.findAndLock(voteId)
                .filter(vote -> vote.collectionId().equals(collection.id()))
                .orElseThrow(VoteNotFoundException::new);
    }

    private static void refuseEnded(Vote vote) {
        if (vote.isEnded()) {
            throw new VoteEndedException();
        }
    }

    private static void refuseNotAllowed(OpenCollection collection, Vote vote) {
        if (VoteViews.whyNot(collection, vote) != null) {
            throw new VoteNotPossibleException();
        }
    }
}
