package com.veryplace.votes.internal.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

record SharedAnswerRequest(
        @NotNull UUID voteId, @NotNull @Valid NewAnswerRequest answer) {}
