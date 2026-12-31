package com.veryplace.votes.internal.web;

import com.veryplace.votes.internal.persistence.Choice;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** @param choices everything that I choose now. An empty list takes my vote back */
record MyVoteRequest(
        @NotNull @Size(max = 500, message = "must have at most 500 answers")
        List<@NotNull @Valid ChoiceRequest> choices) {

    Map<UUID, Choice> toChoices() {
        // The last one wins when the same answer comes twice.
        return choices.stream()
                .collect(Collectors.toMap(ChoiceRequest::answerId, ChoiceRequest::choice, (_, last) -> last));
    }

    /** @param choice always YES when the vote is not YES_MAYBE_NO */
    record ChoiceRequest(@NotNull UUID answerId, @NotNull Choice choice) {}
}
