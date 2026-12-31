package com.veryplace.votes.internal.web;

import com.veryplace.votes.internal.persistence.VoteAbout;
import com.veryplace.votes.internal.persistence.VoteWay;
import com.veryplace.votes.internal.service.NewVote;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/**
 * @param sectionId only the things of this section. Only for a vote about things
 * @param maxChoices how many answers one person can choose. Only for CHOOSE, and 1 without it
 * @param answers only for a question
 */
record NewVoteRequest(
        @NotNull VoteAbout about,
        UUID sectionId,
        @NotNull VoteWay way,
        @Min(1) @Max(30) Integer maxChoices,
        @NotNull @Valid VoteRulesRequest rules,

        @Size(max = 30, message = "must have at most 30 answers")
        List<@NotNull @Valid NewAnswerRequest> answers) {

    NewVote toVote() {
        return new NewVote(
                about,
                sectionId,
                way,
                maxChoices == null ? 1 : maxChoices,
                rules.toRules(),
                answers == null
                        ? List.of()
                        : answers.stream().map(NewAnswerRequest::toAnswer).toList());
    }
}
