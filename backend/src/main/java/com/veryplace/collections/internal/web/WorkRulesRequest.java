package com.veryplace.collections.internal.web;

import com.veryplace.collections.internal.persistence.Taking;
import com.veryplace.collections.internal.persistence.WorkRules;
import jakarta.validation.constraints.NotNull;

/**
 * @param taking OPEN lets everybody take something who can open the collection and has a login
 * @param checksWork what somebody finished waits until the owner or an editor looks at it
 * @param tellsDone the owner gets one email each day about finished work
 */
record WorkRulesRequest(
        @NotNull Taking taking,
        @NotNull Boolean checksWork,
        @NotNull Boolean tellsDone) {

    WorkRules toRules() {
        return new WorkRules(taking, checksWork, tellsDone);
    }
}
