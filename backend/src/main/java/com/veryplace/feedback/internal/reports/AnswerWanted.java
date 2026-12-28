package com.veryplace.feedback.internal.reports;

import java.util.UUID;

/** Somebody reported something and left an email address for an answer. */
record AnswerWanted(UUID reportId) {}
