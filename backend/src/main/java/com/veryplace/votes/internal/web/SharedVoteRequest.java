package com.veryplace.votes.internal.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

record SharedVoteRequest(
        @NotNull UUID voteId, @NotNull @Valid MyVoteRequest vote) {}
