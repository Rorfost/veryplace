package com.veryplace.votes.internal.web;

import com.veryplace.account.Person;
import com.veryplace.votes.internal.persistence.Choice;
import com.veryplace.votes.internal.persistence.ResultTime;
import com.veryplace.votes.internal.persistence.Vote;
import com.veryplace.votes.internal.persistence.VoteAbout;
import com.veryplace.votes.internal.persistence.VoteAnswer;
import com.veryplace.votes.internal.persistence.VoteWay;
import com.veryplace.votes.internal.service.VoteView;
import com.veryplace.votes.internal.service.VoteView.AnswerResult;
import com.veryplace.votes.internal.service.VoteView.CannotVote;
import com.veryplace.votes.internal.service.VoteView.HiddenResult;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * A vote for the user who asks, with nothing that this user may not know.
 *
 * @param sectionId only for the things of one section
 * @param maxChoices how many answers one person can choose. Only for CHOOSE
 * @param endsAt empty when somebody ends it by hand
 * @param startedByMe I started it
 * @param canManage I can change it, end it and decide
 * @param cannotVote why I cannot vote. Empty when I can
 * @param voters how many people voted
 * @param result empty when I may not see it now
 * @param hidden why there is no result. Empty when there is one
 * @param chosenId the decision. Empty as long as there is none
 * @param missing who of the people in the list did not vote yet. Empty for everybody who may not know it
 */
record VoteResponse(
        UUID id,
        VoteAbout about,
        @Schema(nullable = true) UUID sectionId,
        String question,
        VoteWay way,
        int maxChoices,
        @Schema(nullable = true) Instant endsAt,
        boolean isEnded,
        boolean showsNames,
        ResultTime showsResult,
        boolean visitorsSeeResult,
        boolean onlyPeople,
        boolean peopleAddAnswers,
        boolean startedByMe,
        boolean canManage,
        @Schema(nullable = true) CannotVote cannotVote,
        int voters,
        List<AnswerResponse> answers,
        @Schema(nullable = true) HiddenResult hidden,
        @Schema(nullable = true) UUID chosenId,
        @Schema(nullable = true) List<Person> missing,
        boolean canRemind) {

    static VoteResponse from(VoteView view) {
        Vote vote = view.vote();
        Map<UUID, AnswerResult> results = view.result() == null
                ? Map.of()
                : view.result().stream().collect(Collectors.toMap(AnswerResult::answerId, Function.identity()));

        return new VoteResponse(
                vote.id(),
                vote.about(),
                vote.sectionId(),
                vote.question(),
                vote.way(),
                vote.maxChoices(),
                vote.endsAt(),
                vote.isEnded(),
                vote.showsNames(),
                vote.showsResult(),
                vote.visitorsSeeResult(),
                vote.onlyPeople(),
                vote.peopleAddAnswers(),
                view.startedByMe(),
                view.canManage(),
                view.cannotVote(),
                view.voters(),
                view.answers().stream()
                        .map(answer ->
                                AnswerResponse.from(answer, view.mine().get(answer.id()), results.get(answer.id())))
                        .toList(),
                view.hidden(),
                vote.chosenId(),
                view.missing(),
                view.canRemind());
    }

    /**
     * @param id the ID of the answer. For a thing, its place in the collection
     * @param text for a thing, its name. Empty for a thing without a name
     * @param day only for an answer that is a day
     * @param mine what I chose. Empty when I did not choose this answer
     * @param result empty when I may not see it now
     */
    record AnswerResponse(
            UUID id,
            @Schema(nullable = true) String text,
            @Schema(nullable = true) LocalDate day,
            @Schema(nullable = true) Choice mine,
            @Schema(nullable = true) AnswerNumbersResponse result) {

        static AnswerResponse from(VoteAnswer answer, Choice mine, AnswerResult result) {
            return new AnswerResponse(
                    answer.id(), answer.text(), answer.day(), mine, AnswerNumbersResponse.from(result));
        }
    }

    /** @param people who said what. An empty list when the vote is without names */
    record AnswerNumbersResponse(int yes, int maybe, int no, List<VoterResponse> people) {

        static AnswerNumbersResponse from(AnswerResult result) {
            return result == null
                    ? null
                    : new AnswerNumbersResponse(
                            result.numbers().getOrDefault(Choice.YES, 0),
                            result.numbers().getOrDefault(Choice.MAYBE, 0),
                            result.numbers().getOrDefault(Choice.NO, 0),
                            result.people().stream()
                                    .map(voter -> new VoterResponse(voter.isMe(), voter.person(), voter.choice()))
                                    .toList());
        }
    }

    /** @param person empty for myself, and for somebody who left VeryPlace */
    record VoterResponse(
            boolean isMe, @Schema(nullable = true) Person person, Choice choice) {}
}
