package com.veryplace.account.internal.persistence;

/** @param newActive the active accounts that are new */
public record AccountCounts(long active, long newActive, long waiting, long blocked, long deleted) {}
