package com.veryplace.votes.internal.service;

import com.veryplace.access.Right;
import com.veryplace.collections.OpenCollections;
import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportPart;
import com.veryplace.votes.internal.persistence.Ballot;
import com.veryplace.votes.internal.persistence.Choice;
import com.veryplace.votes.internal.persistence.Vote;
import com.veryplace.votes.internal.persistence.VoteRepository;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The results of the own votes, and what this person said in all votes. Never what others said. */
@Component
@RequiredArgsConstructor
class VoteExport implements ExportPart {

    private final VoteRepository votes;
    private final VoteService service;
    private final VoteViews views;
    private final OpenCollections collections;

    @Override
    public void write(UUID accountId, ExportFiles files) {
        files.addJsonList(
                "votes",
                votes.findAllOf(accountId).stream()
                        .map(Vote::collectionId)
                        .distinct()
                        .flatMap(collectionId ->
                                service.findAll(collections.open(accountId, collectionId, Right.VIEW)).stream())
                        .map(ExportedVote::from));
        files.addJsonList(
                "my-choices",
                votes.findBallotsOf(accountId).stream().map(this::toMyChoices).filter(Objects::nonNull));
    }

    private ExportedChoices toMyChoices(Ballot ballot) {
        Vote vote = votes.find(ballot.voteId()).orElse(null);

        if (vote == null) {
            return null;
        }

        Map<String, Choice> choices = new LinkedHashMap<>();
        views.findAnswers(vote).stream()
                .filter(answer -> ballot.choices().containsKey(answer.id()))
                .forEach(answer -> choices.put(answer.text(), ballot.choices().get(answer.id())));

        return new ExportedChoices(vote.question(), choices);
    }

    private record ExportedChoices(String question, Map<String, Choice> choices) {}

    /** @param results empty without names, as long as fewer than 3 people voted */
    private record ExportedVote(
            String question, Instant endsAt, boolean isEnded, int voters, List<ExportedAnswer> results) {

        static ExportedVote from(VoteView view) {
            Map<UUID, Map<Choice, Integer>> numbers = view.result() == null
                    ? Map.of()
                    : view.result().stream()
                            .collect(Collectors.toMap(VoteView.AnswerResult::answerId, VoteView.AnswerResult::numbers));

            return new ExportedVote(
                    view.vote().question(),
                    view.vote().endsAt(),
                    view.vote().isEnded(),
                    view.voters(),
                    view.answers().stream()
                            .map(answer -> new ExportedAnswer(
                                    answer.text(),
                                    answer.id().equals(view.vote().chosenId()),
                                    numbers.getOrDefault(answer.id(), Map.of())))
                            .toList());
        }
    }

    private record ExportedAnswer(String answer, boolean isChosen, Map<Choice, Integer> numbers) {}
}
