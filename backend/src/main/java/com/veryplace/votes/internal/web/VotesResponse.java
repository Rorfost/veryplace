package com.veryplace.votes.internal.web;

import com.veryplace.votes.internal.service.VoteView;
import java.util.List;

/** @param votes the newest is first */
record VotesResponse(List<VoteResponse> votes) {

    static VotesResponse from(List<VoteView> votes) {
        return new VotesResponse(votes.stream().map(VoteResponse::from).toList());
    }
}
