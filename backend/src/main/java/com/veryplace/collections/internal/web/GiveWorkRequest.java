package com.veryplace.collections.internal.web;

import com.veryplace.common.UserInput;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/**
 * @param placeIds the things to give
 * @param personId from the list "people" of the collection. Without it, the owner gets the things
 * @param note one sentence for this person, such as "Please before Friday"
 */
record GiveWorkRequest(
        @NotEmpty @Size(max = 50, message = "must have at most 50 things")
        List<@NotNull UUID> placeIds,

        UUID personId,

        @Size(max = WORDS_LENGTH, message = WORDS_MESSAGE) String note) {

    static final int WORDS_LENGTH = 200;
    static final String WORDS_MESSAGE = "must have at most 200 characters";

    GiveWorkRequest {
        note = UserInput.onOneLine(note);
    }

    /** Leaves out the note, because this could appear in the logs. */
    @Override
    public String toString() {
        return "GiveWorkRequest[hidden]";
    }
}
