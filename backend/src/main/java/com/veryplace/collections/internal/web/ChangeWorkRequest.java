package com.veryplace.collections.internal.web;

import com.veryplace.common.UserInput;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * @param isDone true when it is finished, and false when something is missing or somebody ticked it by mistake
 * @param answer what is missing, in one sentence
 */
record ChangeWorkRequest(
        @NotNull Boolean isDone,

        @Size(max = GiveWorkRequest.WORDS_LENGTH, message = GiveWorkRequest.WORDS_MESSAGE)
        String answer) {

    ChangeWorkRequest {
        answer = UserInput.onOneLine(answer);
    }

    /** Leaves out the answer, because this could appear in the logs. */
    @Override
    public String toString() {
        return "ChangeWorkRequest[hidden]";
    }
}
