package com.veryplace.votes.internal.service;

import com.veryplace.access.Right;
import com.veryplace.account.AccountService;
import com.veryplace.account.Person;
import com.veryplace.collections.OpenCollection;
import com.veryplace.collections.OpenCollections;
import com.veryplace.votes.internal.persistence.Ballot;
import com.veryplace.votes.internal.persistence.Choice;
import com.veryplace.votes.internal.persistence.ResultTime;
import com.veryplace.votes.internal.persistence.Vote;
import com.veryplace.votes.internal.persistence.VoteAbout;
import com.veryplace.votes.internal.persistence.VoteAnswer;
import com.veryplace.votes.internal.persistence.VoteRepository;
import com.veryplace.votes.internal.service.VoteView.AnswerResult;
import com.veryplace.votes.internal.service.VoteView.CannotVote;
import com.veryplace.votes.internal.service.VoteView.HiddenResult;
import com.veryplace.votes.internal.service.VoteView.Voter;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Decides what each person sees of a vote. All rules about names and results are only here. */
@Component
@RequiredArgsConstructor
class VoteViews {

    /** With two votes, both people would know what the other one chose. */
    static final int FEWEST_WITHOUT_NAMES = 3;

    private final VoteRepository votes;
    private final OpenCollections collections;
    private final AccountService accounts;

    List<VoteView> describe(OpenCollection collection, List<Vote> found) {
        if (found.isEmpty()) {
            return List.of();
        }

        List<UUID> ids = found.stream().map(Vote::id).toList();
        Map<UUID, List<VoteAnswer>> answers =
                votes.findAnswers(ids).stream().collect(Collectors.groupingBy(VoteAnswer::voteId));
        Map<UUID, List<Ballot>> ballots = findCounting(collection, found);
        List<OpenCollections.VisibleThing> things = found.stream().anyMatch(vote -> vote.about() == VoteAbout.THINGS)
                ? collections.findThings(collection.ownerId(), collection.id())
                : List.of();

        return found.stream()
                .map(vote -> describe(
                        collection,
                        vote,
                        vote.about() == VoteAbout.THINGS
                                ? toAnswers(vote, things)
                                : answers.getOrDefault(vote.id(), List.of()),
                        ballots.getOrDefault(vote.id(), List.of())))
                .toList();
    }

    /** The answers that people can choose now. */
    List<VoteAnswer> findAnswers(Vote vote) {
        return vote.about() == VoteAbout.THINGS
                ? toAnswers(vote, collections.findThings(vote.accountId(), vote.collectionId()))
                : votes.findAnswers(List.of(vote.id()));
    }

    /** Everything that counts, for the numbers that stay after the end. */
    List<Ballot> findCounting(Vote vote) {
        return keepWelcome(vote, votes.findBallots(List.of(vote.id())));
    }

    static Map<UUID, Map<Choice, Integer>> count(List<Ballot> ballots) {
        Map<UUID, Map<Choice, Integer>> numbers = new HashMap<>();

        for (Ballot ballot : ballots) {
            ballot.choices()
                    .forEach((answerId, choice) -> numbers.computeIfAbsent(answerId, _ -> new EnumMap<>(Choice.class))
                            .merge(choice, 1, Integer::sum));
        }

        return numbers;
    }

    private Map<UUID, List<Ballot>> findCounting(OpenCollection collection, List<Vote> found) {
        Map<UUID, List<Ballot>> all = votes
                .findBallots(found.stream().map(Vote::id).toList())
                .stream()
                .collect(Collectors.groupingBy(Ballot::voteId));
        Map<UUID, List<Ballot>> counting = new HashMap<>();
        found.forEach(vote -> counting.put(vote.id(), keepWelcome(vote, all.getOrDefault(vote.id(), List.of()))));

        return counting;
    }

    /**
     * With names, an open vote counts only as long as the person can open the collection. Without names, it always counts.
     * Otherwise the owner could remove somebody and read the vote in the numbers.
     */
    private List<Ballot> keepWelcome(Vote vote, List<Ballot> ballots) {
        if (!vote.showsNames() || vote.endedAt() != null || ballots.isEmpty()) {
            return ballots;
        }

        Map<UUID, UUID> linkOf = new HashMap<>();
        ballots.forEach(ballot -> linkOf.put(ballot.accountId(), ballot.linkId()));
        Set<UUID> welcome = collections.findStillWelcome(vote.accountId(), vote.collectionId(), linkOf);

        return ballots.stream()
                .filter(ballot -> welcome.contains(ballot.accountId()))
                .toList();
    }

    private static List<VoteAnswer> toAnswers(Vote vote, List<OpenCollections.VisibleThing> things) {
        return things.stream()
                .filter(thing -> vote.sectionId() == null || vote.sectionId().equals(thing.sectionId()))
                .map(thing -> new VoteAnswer(thing.placeId(), vote.id(), thing.name(), null, null))
                .toList();
    }

    private VoteView describe(OpenCollection me, Vote vote, List<VoteAnswer> answers, List<Ballot> ballots) {
        // "answers" can be older than a vote, for example when a thing left the collection.
        Set<UUID> answerIds = answers.stream().map(VoteAnswer::id).collect(Collectors.toSet());
        Map<UUID, Choice> mine = ballots.stream()
                .filter(ballot -> ballot.accountId().equals(me.accountId()))
                .findFirst()
                .map(ballot -> keepOnly(answerIds, ballot.choices()))
                .orElse(Map.of());
        boolean canManage = canManage(me, vote);
        int voters = vote.voters() == null ? ballots.size() : vote.voters();
        HiddenResult hidden = whyHidden(me, vote, voters, !mine.isEmpty());

        return new VoteView(
                vote,
                answers,
                vote.startedBy() == null ? me.isOwner() : vote.startedBy().equals(me.accountId()),
                canManage,
                whyNot(me, vote),
                voters,
                hidden == null ? findResult(me, vote, answers, ballots) : null,
                hidden,
                mine,
                canManage && vote.showsNames() && !vote.isEnded() ? findMissing(vote, ballots) : null,
                canManage && vote.showsNames() && !vote.isEnded() && vote.remindedAt() == null);
    }

    static boolean canManage(OpenCollection me, Vote vote) {
        return me.isOwner()
                || (me.right().includes(Right.EDIT)
                        && me.accountId() != null
                        && me.accountId().equals(vote.startedBy()));
    }

    static CannotVote whyNot(OpenCollection me, Vote vote) {
        if (vote.isEnded()) {
            return CannotVote.ENDED;
        }

        if (me.accountId() == null) {
            return CannotVote.LOG_IN;
        }

        return !me.canTakePart() || (vote.onlyPeople() && !me.isInList()) ? CannotVote.ONLY_PEOPLE : null;
    }

    private static HiddenResult whyHidden(OpenCollection me, Vote vote, int voters, boolean hasVoted) {
        if (!me.isOwner()) {
            if (me.accountId() == null && !vote.visitorsSeeResult()) {
                return HiddenResult.LOG_IN;
            }

            if (!vote.isEnded() && vote.showsResult() == ResultTime.AT_END) {
                return HiddenResult.AT_END;
            }

            if (!vote.isEnded() && vote.showsResult() == ResultTime.AFTER_VOTE && !hasVoted) {
                return HiddenResult.VOTE_FIRST;
            }
        }

        return !vote.showsNames() && voters < FEWEST_WITHOUT_NAMES ? HiddenResult.TOO_FEW : null;
    }

    private List<AnswerResult> findResult(
            OpenCollection me, Vote vote, List<VoteAnswer> answers, List<Ballot> ballots) {
        Map<UUID, Map<Choice, Integer>> numbers = vote.numbers() == null ? count(ballots) : vote.numbers();
        // Somebody without a login never sees who voted, also when the numbers are for everybody.
        boolean hasNames = vote.showsNames() && me.accountId() != null;
        Map<UUID, Person> people = hasNames
                ? accounts.findPeople(ballots.stream().map(Ballot::accountId).toList())
                : Map.of();

        return answers.stream()
                .map(answer -> new AnswerResult(
                        answer.id(),
                        numbers.getOrDefault(answer.id(), Map.of()),
                        hasNames ? findVoters(me, answer.id(), ballots, people) : List.of()))
                .toList();
    }

    private static List<Voter> findVoters(
            OpenCollection me, UUID answerId, List<Ballot> ballots, Map<UUID, Person> people) {
        return ballots.stream()
                .filter(ballot -> ballot.choices().containsKey(answerId))
                .map(ballot -> {
                    boolean isMe = ballot.accountId().equals(me.accountId());

                    return new Voter(
                            isMe,
                            isMe ? null : people.get(ballot.accountId()),
                            ballot.choices().get(answerId));
                })
                .toList();
    }

    private List<Person> findMissing(Vote vote, List<Ballot> ballots) {
        return List.copyOf(
                accounts.findPeople(findMissingAccounts(vote, ballots)).values());
    }

    /** Only people in the list, because nobody knows who else has the link. */
    List<UUID> findMissingAccounts(Vote vote, List<Ballot> ballots) {
        Set<UUID> voted = ballots.stream().map(Ballot::accountId).collect(Collectors.toSet());

        return collections.findPeopleIn(vote.accountId(), vote.collectionId()).stream()
                .filter(accountId -> !voted.contains(accountId))
                .toList();
    }

    private static Map<UUID, Choice> keepOnly(Set<UUID> answerIds, Map<UUID, Choice> choices) {
        return choices.entrySet().stream()
                .filter(choice -> answerIds.contains(choice.getKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }
}
