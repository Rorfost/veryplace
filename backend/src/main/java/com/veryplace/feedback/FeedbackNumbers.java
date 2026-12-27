package com.veryplace.feedback;

/**
 * How much waits for the admin.
 *
 * @param newCases shared items that somebody reported
 * @param newMessages problems and ideas of users
 */
public record FeedbackNumbers(long newCases, long casesInProgress, long newMessages, long messagesInProgress) {}
