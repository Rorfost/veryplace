package com.veryplace.votes.internal.web;

import java.util.UUID;

/** @param answerId without it, nothing is decided */
record ChosenAnswerRequest(UUID answerId) {}
