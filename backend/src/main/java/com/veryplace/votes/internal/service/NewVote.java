package com.veryplace.votes.internal.service;

import com.veryplace.votes.internal.persistence.VoteAbout;
import com.veryplace.votes.internal.persistence.VoteRules;
import com.veryplace.votes.internal.persistence.VoteWay;
import java.util.List;
import java.util.UUID;

/**
 * @param sectionId only for the things of one section
 * @param answers only for a question
 */
public record NewVote(
        VoteAbout about, UUID sectionId, VoteWay way, int maxChoices, VoteRules rules, List<NewAnswer> answers) {}
