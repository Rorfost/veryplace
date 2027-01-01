package com.veryplace.community.internal.service;

/**
 * What everybody sees about a person with a public profile.
 *
 * @param collections the public ones
 * @param isFollowed the reader follows this person. Always false without a login
 * @param isMe the reader is this person
 */
public record PersonNumbers(int collections, int followers, int following, boolean isFollowed, boolean isMe) {}
