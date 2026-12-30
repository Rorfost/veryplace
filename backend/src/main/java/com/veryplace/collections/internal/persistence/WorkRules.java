package com.veryplace.collections.internal.persistence;

/**
 * @param checksWork what somebody finished waits until the owner or an editor looks at it
 * @param tellsDone the owner gets one email each day about finished work
 */
public record WorkRules(Taking taking, boolean checksWork, boolean tellsDone) {}
